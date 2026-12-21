package gym.controller;

import gym.data.UserEntity;
import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import gym.enums.Role;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestEntities;
import gym.integration.TestProblems;
import gym.integration.TestTokens;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class AuthenticationControllerIT {

    private static final Long USER_ID = 10L;
    private static final int TOKEN_VERSION = 4;
    private static final String USERNAME = "John_Smith";
    private static final String LOGIN_URI = "/auth/login";
    private static final String LOGOUT_URI = "/auth/logout";
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(5);
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, TestEntities.PASSWORD);
    private static final Credentials WRONG_CREDENTIALS = new Credentials(USERNAME, "Wrong12345!");
    private static final ProblemDetail AUTHENTICATION_FAILED = TestProblems.problem(
            HttpStatus.UNAUTHORIZED,
            "authentication-failed",
            "Authentication Failed",
            "Username or password is wrong, or the account is inactive.",
            LOGIN_URI);

    private final ApiClient apiClient;
    private final JsonMapper jsonMapper;
    private final TestTokens testTokens;
    private final JwtDecoder jwtDecoder;
    private final UserRepository userRepository;

    private UserEntity user;

    AuthenticationControllerIT(
            ApiClient apiClient,
            JsonMapper jsonMapper,
            TestTokens testTokens,
            JwtDecoder jwtDecoder,
            UserRepository userRepository) {
        this.apiClient = apiClient;
        this.jsonMapper = jsonMapper;
        this.testTokens = testTokens;
        this.jwtDecoder = jwtDecoder;
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        user = user();
    }

    @Test
    void login_correctCredentials_returnsValidAccessToken() throws Exception {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, CREDENTIALS);
        assertThat(response).hasStatus(HttpStatus.OK);

        var body = response.getResponse().getContentAsString();
        var accessToken = jsonMapper.readValue(body, AccessToken.class);
        assertThat(accessToken.tokenType()).isEqualTo("Bearer");
        assertThat(accessToken.expiresIn()).isEqualTo(TOKEN_LIFETIME.toSeconds());

        var token = jwtDecoder.decode(accessToken.accessToken());
        assertThat(token.getSubject()).isEqualTo(USER_ID.toString());
        assertThat(token.getClaimAsString(TokenClaims.ROLE)).isEqualTo("TRAINEE");
        assertThat(token.<Long>getClaim(TokenClaims.TOKEN_VERSION)).isEqualTo(TOKEN_VERSION);
        assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(TOKEN_LIFETIME);

        verify(userRepository).findByUsername(USERNAME);
        verify(userRepository).findLockedById(USER_ID);
        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION);
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_wrongPassword_returnsUnauthorizedAndRecordsFailure() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(userRepository.findLockedByUsername(USERNAME)).thenReturn(Optional.of(user));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, WRONG_CREDENTIALS);

        assertThat(response)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(AUTHENTICATION_FAILED);

        verify(userRepository).findByUsername(USERNAME);
        verify(userRepository).findLockedByUsername(USERNAME);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());

        var saved = captor.getValue();
        var lastFailedAt = saved.getAuthenticationState().getLastFailedAt();
        assertThat(lastFailedAt).isNotNull();

        var expectedUser = user();
        expectedUser.getAuthenticationState().setFailedAttempts(1);
        expectedUser.getAuthenticationState().setLastFailedAt(lastFailedAt);
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedUser);
    }

    @Test
    void login_lastAllowedFailure_locksUserAndRevokesTokens() {
        user.getAuthenticationState().setFailedAttempts(2);
        user.getAuthenticationState().setLastFailedAt(Instant.now());
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(userRepository.findLockedByUsername(USERNAME)).thenReturn(Optional.of(user));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, WRONG_CREDENTIALS);

        assertThat(response)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(AUTHENTICATION_FAILED);

        verify(userRepository).findByUsername(USERNAME);
        verify(userRepository).findLockedByUsername(USERNAME);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());

        var saved = captor.getValue();
        var lastFailedAt = saved.getAuthenticationState().getLastFailedAt();
        var expectedUser = user();
        expectedUser.getAuthenticationState().setTokenVersion(TOKEN_VERSION + 1);
        expectedUser.getAuthenticationState().setLastFailedAt(lastFailedAt);
        expectedUser.getAuthenticationState().setLockedUntil(lastFailedAt.plus(LOCK_DURATION));

        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedUser);
    }

    @Test
    void login_lockedUser_returnsTooManyRequests() {
        user.getAuthenticationState().setLockedUntil(Instant.now().plus(LOCK_DURATION));
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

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
        verify(userRepository).findByUsername(USERNAME);
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_lockExpired_logsInAndResetsFailures() {
        user.getAuthenticationState().setLastFailedAt(Instant.now().minus(LOCK_DURATION));
        user.getAuthenticationState().setLockedUntil(Instant.now().minusSeconds(1));
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.of(user));

        var response = apiClient.send(HttpMethod.POST, LOGIN_URI, CREDENTIALS);

        assertThat(response).hasStatus(HttpStatus.OK);
        verify(userRepository).findByUsername(USERNAME);
        verify(userRepository).findLockedById(USER_ID);
        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(user());
    }

    @Test
    void logout_activeToken_revokesTokens() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.of(user));

        var response = apiClient.sendWithToken(testTokens.accessToken(user), HttpMethod.POST, LOGOUT_URI);

        assertThat(response).hasStatus(HttpStatus.NO_CONTENT).body().isEmpty();
        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION);
        verify(userRepository).findLockedById(USER_ID);
        var expectedUser = user();
        expectedUser.getAuthenticationState().setTokenVersion(TOKEN_VERSION + 1);
        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedUser);
    }

    @Test
    void logout_revokedToken_returnsUnauthorized() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION))
                .thenReturn(false);

        var response = apiClient.sendWithToken(testTokens.accessToken(user), HttpMethod.POST, LOGOUT_URI);

        var status = HttpStatus.UNAUTHORIZED;
        var expected = TestProblems.authenticationRequired(LOGOUT_URI);
        assertThat(response)
                .hasStatus(status)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION);
        verify(userRepository, never()).save(any());
    }

    @Test
    void logout_noToken_returnsUnauthorized() {
        var response = apiClient.send(HttpMethod.POST, LOGOUT_URI);

        var status = HttpStatus.UNAUTHORIZED;
        var expected = TestProblems.authenticationRequired(LOGOUT_URI);
        assertThat(response).hasStatus(status).hasHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        assertThat(response).bodyJson().convertTo(ProblemDetail.class).isEqualTo(expected);
        verifyNoInteractions(userRepository);
    }

    private static UserEntity user() {
        var user = TestEntities.user("John", "Smith", Role.TRAINEE);
        user.setId(USER_ID);
        user.getAuthenticationState().setTokenVersion(TOKEN_VERSION);
        return user;
    }
}
