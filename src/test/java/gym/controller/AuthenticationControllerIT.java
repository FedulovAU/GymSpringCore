package gym.controller;

import gym.data.AuthenticationStateEntity;
import gym.data.UserEntity;
import gym.dto.response.AccessToken;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestProblems;
import gym.integration.TestTokens;
import gym.repository.AuthenticationStateRepository;
import gym.repository.UserRepository;
import gym.security.TokenClaims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static gym.controller.ControllerITPreconditionsUtil.AUTHENTICATION_FAILED;
import static gym.controller.ControllerITPreconditionsUtil.CREDENTIALS;
import static gym.controller.ControllerITPreconditionsUtil.LOCK_DURATION;
import static gym.controller.ControllerITPreconditionsUtil.LOGIN_URI;
import static gym.controller.ControllerITPreconditionsUtil.LOGOUT_URI;
import static gym.controller.ControllerITPreconditionsUtil.TOKEN_LIFETIME;
import static gym.controller.ControllerITPreconditionsUtil.TOKEN_VERSION;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.WRONG_CREDENTIALS;
import static gym.controller.ControllerITPreconditionsUtil.authenticationState;
import static gym.controller.ControllerITPreconditionsUtil.traineeJohnSmith;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class AuthenticationControllerIT {

    private final ApiClient apiClient;
    private final JsonMapper jsonMapper;
    private final TestTokens testTokens;
    private final JwtDecoder jwtDecoder;
    private final UserRepository userRepository;
    private final AuthenticationStateRepository authenticationStateRepository;

    private UserEntity user;
    private AuthenticationStateEntity state;

    AuthenticationControllerIT(
            ApiClient apiClient,
            JsonMapper jsonMapper,
            TestTokens testTokens,
            JwtDecoder jwtDecoder,
            UserRepository userRepository,
            AuthenticationStateRepository authenticationStateRepository) {
        this.apiClient = apiClient;
        this.jsonMapper = jsonMapper;
        this.testTokens = testTokens;
        this.jwtDecoder = jwtDecoder;
        this.userRepository = userRepository;
        this.authenticationStateRepository = authenticationStateRepository;
    }

    @BeforeEach
    void setUp() {
        user = traineeJohnSmith().getUser();
        state = authenticationState(TRAINEE_JOHN_SMITH_USER_ID);
    }

    @Test
    void login_correctCredentials_returnsValidAccessToken() throws Exception {
        when(userRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(user));
        when(authenticationStateRepository.findByUserId(TRAINEE_JOHN_SMITH_USER_ID)).thenReturn(Optional.of(state));
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(state));
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, CREDENTIALS);
        assertThat(response).hasStatus(HttpStatus.OK);

        var body = response.getResponse().getContentAsString();
        var accessToken = jsonMapper.readValue(body, AccessToken.class);
        assertThat(accessToken.tokenType()).isEqualTo("Bearer");
        assertThat(accessToken.expiresIn()).isEqualTo(TOKEN_LIFETIME.toSeconds());

        var token = jwtDecoder.decode(accessToken.accessToken());
        assertThat(token.getSubject()).isEqualTo(TRAINEE_JOHN_SMITH_USER_ID.toString());
        assertThat(token.getClaimAsString(TokenClaims.ROLE)).isEqualTo("TRAINEE");
        assertThat(token.<Long>getClaim(TokenClaims.TOKEN_VERSION)).isEqualTo(TOKEN_VERSION);
        assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(TOKEN_LIFETIME);

        verify(userRepository).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(authenticationStateRepository).findByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION);
        verify(authenticationStateRepository, never()).save(any());
    }

    @Test
    void login_wrongPassword_returnsUnauthorizedAndRecordsFailure() {
        when(userRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(user));
        when(authenticationStateRepository.findByUserId(TRAINEE_JOHN_SMITH_USER_ID)).thenReturn(Optional.of(state));
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(state));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, WRONG_CREDENTIALS);

        assertThat(response)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(AUTHENTICATION_FAILED);

        verify(userRepository, times(2)).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(authenticationStateRepository).findByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);

        var captor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(captor.capture());

        var saved = captor.getValue();
        var lastFailedAt = saved.getLastFailedAt();
        assertThat(lastFailedAt).isNotNull();

        var expectedState = authenticationState(TRAINEE_JOHN_SMITH_USER_ID);
        expectedState.setFailedAttempts(1);
        expectedState.setLastFailedAt(lastFailedAt);
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void login_lastAllowedFailure_locksUserAndRevokesTokens() {
        state.setFailedAttempts(2);
        state.setLastFailedAt(Instant.now());
        when(userRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(user));
        when(authenticationStateRepository.findByUserId(TRAINEE_JOHN_SMITH_USER_ID)).thenReturn(Optional.of(state));
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(state));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, WRONG_CREDENTIALS);

        assertThat(response)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(AUTHENTICATION_FAILED);

        verify(userRepository, times(2)).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(authenticationStateRepository).findByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);

        var captor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(captor.capture());

        var saved = captor.getValue();
        var lastFailedAt = saved.getLastFailedAt();
        var expectedState = authenticationState(TRAINEE_JOHN_SMITH_USER_ID);
        expectedState.setTokenVersion(TOKEN_VERSION + 1);
        expectedState.setLastFailedAt(lastFailedAt);
        expectedState.setLockedUntil(lastFailedAt.plus(LOCK_DURATION));

        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void login_lockedUser_returnsTooManyRequests() {
        state.setLockedUntil(Instant.now().plus(LOCK_DURATION));
        when(userRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(user));
        when(authenticationStateRepository.findByUserId(TRAINEE_JOHN_SMITH_USER_ID)).thenReturn(Optional.of(state));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, CREDENTIALS);

        var status = HttpStatus.TOO_MANY_REQUESTS;
        var title = "Too Many Login Attempts";
        var detail = "Too many failed login attempts. Please try again later.";
        var expected = TestProblems.problem(status, "too-many-login-attempts", title, detail, LOGIN_URI);

        assertThat(response)
                .hasStatus(status)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(userRepository).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(authenticationStateRepository).findByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        verify(authenticationStateRepository, never()).save(any());
    }

    @Test
    void login_lockExpired_logsInAndResetsFailures() {
        state.setLastFailedAt(Instant.now().minus(LOCK_DURATION));
        state.setLockedUntil(Instant.now().minusSeconds(1));
        when(userRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(user));
        when(authenticationStateRepository.findByUserId(TRAINEE_JOHN_SMITH_USER_ID)).thenReturn(Optional.of(state));
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(state));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, CREDENTIALS);

        assertThat(response).hasStatus(HttpStatus.OK);
        verify(userRepository).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(authenticationStateRepository).findByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        var captor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(captor.capture());
        var expectedState = authenticationState(TRAINEE_JOHN_SMITH_USER_ID);
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void logout_activeToken_revokesTokens() {
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(state));

        var accessToken = testTokens.accessToken(user, TOKEN_VERSION);
        var response = apiClient.sendWithToken(accessToken, HttpMethod.POST, LOGOUT_URI);

        assertThat(response).hasStatus(HttpStatus.NO_CONTENT).body().isEmpty();
        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);
        var expectedState = authenticationState(TRAINEE_JOHN_SMITH_USER_ID);
        expectedState.setTokenVersion(TOKEN_VERSION + 1);
        var captor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void logout_revokedToken_returnsUnauthorized() {
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION))
                .thenReturn(false);

        var accessToken = testTokens.accessToken(user, TOKEN_VERSION);
        var response = apiClient.sendWithToken(accessToken, HttpMethod.POST, LOGOUT_URI);

        var status = HttpStatus.UNAUTHORIZED;
        var expected = TestProblems.authenticationRequired(LOGOUT_URI);
        assertThat(response)
                .hasStatus(status)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION);
        verify(authenticationStateRepository, never()).save(any());
    }

    @Test
    void logout_noToken_returnsUnauthorized() {
        var response = apiClient.send(HttpMethod.POST, LOGOUT_URI);

        var status = HttpStatus.UNAUTHORIZED;
        var expected = TestProblems.authenticationRequired(LOGOUT_URI);
        assertThat(response).hasStatus(status).hasHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        assertThat(response).bodyJson().convertTo(ProblemDetail.class).isEqualTo(expected);
        verifyNoInteractions(userRepository, authenticationStateRepository);
    }
}
