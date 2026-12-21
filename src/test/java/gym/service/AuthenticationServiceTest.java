package gym.service;

import gym.configuration.SecurityConfigurationProperties;
import gym.data.AuthenticationStateEntity;
import gym.data.UserEntity;
import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import gym.enums.Role;
import gym.monitoring.GymMetrics;
import gym.repository.UserRepository;
import gym.security.GymUserDetails;
import gym.security.TokenClaims;
import gym.service.exception.InvalidCredentialsException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.exception.TooManyLoginAttemptsException;
import gym.service.mapper.GymMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private static final Long USER_ID = 10L;
    private static final int TOKEN_VERSION = 4;
    private static final String USERNAME = "John_Smith";
    private static final String PASSWORD = "secret12345";
    private static final String PASSWORD_HASH = "{bcrypt}hash";
    private static final String TOKEN = "header.payload.signature";
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    private static final Duration ATTEMPT_WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(5);
    private static final List<String> PUBLIC_POST_PATHS = List.of("/auth/login");
    private static final List<String> PUBLIC_PATHS = List.of("/actuator/**");
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, PASSWORD);
    private static final UsernamePasswordAuthenticationToken AUTHENTICATION =
            UsernamePasswordAuthenticationToken.unauthenticated(USERNAME, PASSWORD);
    private static final SecurityConfigurationProperties PROPERTIES = new SecurityConfigurationProperties(
            "secret",
            TOKEN_LIFETIME,
            3,
            ATTEMPT_WINDOW,
            LOCK_DURATION,
            PUBLIC_POST_PATHS,
            PUBLIC_PATHS,
            "HmacSHA256");

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtEncoder jwtEncoder;
    @Mock
    private GymMetrics gymMetrics;
    @Captor
    private ArgumentCaptor<UserEntity> userCaptor;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        var self = service(null);
        service = service(self);
    }

    private AuthenticationService service(AuthenticationService self) {
        return new AuthenticationService(
                authenticationManager,
                userRepository,
                jwtEncoder,
                new GymMapper(),
                gymMetrics,
                PROPERTIES,
                self);
    }

    private static UsernamePasswordAuthenticationToken authenticated() {
        var user = new GymUserDetails(USER_ID, USERNAME, PASSWORD_HASH, Role.TRAINEE, TOKEN_VERSION, true, false);
        return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
    }

    private static UserEntity user(int failedAttempts, Instant lastFailedAt) {
        var user = new UserEntity();
        user.setId(USER_ID);
        user.setUsername(USERNAME);
        user.setPassword(PASSWORD_HASH);
        user.setRole(Role.TRAINEE);
        user.setActive(true);
        var state = new AuthenticationStateEntity();
        state.setUser(user);
        state.setTokenVersion(TOKEN_VERSION);
        state.setFailedAttempts(failedAttempts);
        state.setLastFailedAt(lastFailedAt);
        user.setAuthenticationState(state);
        return user;
    }

    private static Jwt jwt() {
        return Jwt.withTokenValue(TOKEN).header("alg", "HS256").subject(USER_ID.toString()).build();
    }

    @Test
    void login_validCredentials_clearsFailedAttemptsAndReturnsToken() {
        when(authenticationManager.authenticate(AUTHENTICATION)).thenReturn(authenticated());
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.of(user(2, Instant.now())));
        when(jwtEncoder.encode(any())).thenReturn(jwt());

        AccessToken result = service.login(CREDENTIALS);

        assertEquals(new AccessToken(TOKEN, "Bearer", 900), result);
        var parameters = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(parameters.capture());
        var claims = parameters.getValue().getClaims();
        assertEquals(USER_ID.toString(), claims.getSubject());
        assertEquals("TRAINEE", claims.getClaim(TokenClaims.ROLE));
        assertEquals(TOKEN_VERSION, claims.<Integer>getClaim(TokenClaims.TOKEN_VERSION));
        assertEquals(TOKEN_LIFETIME, Duration.between(claims.getIssuedAt(), claims.getExpiresAt()));
        verify(userRepository).save(userCaptor.capture());
        var savedUser = userCaptor.getValue();
        var savedState = savedUser.getAuthenticationState();
        assertEquals(USER_ID, savedUser.getId());
        assertEquals(0, savedState.getFailedAttempts());
        assertNull(savedState.getLastFailedAt());
        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(userRepository).findLockedById(USER_ID);
        verifyNoInteractions(gymMetrics);
    }

    @Test
    void login_validCredentialsWithoutFailedAttempts_savesNothingAndReturnsToken() {
        when(authenticationManager.authenticate(AUTHENTICATION)).thenReturn(authenticated());
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.of(user(0, null)));
        when(jwtEncoder.encode(any())).thenReturn(jwt());

        AccessToken result = service.login(CREDENTIALS);

        assertEquals(TOKEN, result.accessToken());
        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(userRepository).findLockedById(USER_ID);
        verify(userRepository, never()).save(any());
        verify(jwtEncoder).encode(any());
        verifyNoInteractions(gymMetrics);
    }

    @Test
    void login_wrongPasswordWithinWindow_incrementsAttemptsAndThrows() {
        var user = user(1, Instant.now().minusSeconds(60));
        when(authenticationManager.authenticate(AUTHENTICATION)).thenThrow(new BadCredentialsException("Wrong."));
        when(userRepository.findLockedByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () -> service.login(CREDENTIALS));

        verify(userRepository).save(userCaptor.capture());
        var savedUser = userCaptor.getValue();
        var savedState = savedUser.getAuthenticationState();
        assertEquals(USER_ID, savedUser.getId());
        assertEquals(2, savedState.getFailedAttempts());
        assertNull(savedState.getLockedUntil());
        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(userRepository).findLockedByUsername(USERNAME);
        verify(gymMetrics).countAuthenticationFailure();
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void login_wrongPasswordAfterWindow_startsCountingFromOneAndThrows() {
        var user = user(2, Instant.now().minus(ATTEMPT_WINDOW).minusSeconds(1));
        when(authenticationManager.authenticate(AUTHENTICATION)).thenThrow(new BadCredentialsException("Wrong."));
        when(userRepository.findLockedByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () -> service.login(CREDENTIALS));

        verify(userRepository).save(userCaptor.capture());
        var savedUser = userCaptor.getValue();
        var savedState = savedUser.getAuthenticationState();
        assertEquals(USER_ID, savedUser.getId());
        assertEquals(1, savedState.getFailedAttempts());
        assertNull(savedState.getLockedUntil());
        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(userRepository).findLockedByUsername(USERNAME);
        verify(gymMetrics).countAuthenticationFailure();
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void login_thirdWrongPassword_locksUserRevokesTokensAndThrows() {
        var user = user(2, Instant.now().minusSeconds(60));
        when(authenticationManager.authenticate(AUTHENTICATION)).thenThrow(new BadCredentialsException("Wrong."));
        when(userRepository.findLockedByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () -> service.login(CREDENTIALS));

        verify(userRepository).save(userCaptor.capture());
        var savedUser = userCaptor.getValue();
        var savedState = savedUser.getAuthenticationState();
        assertEquals(USER_ID, savedUser.getId());
        assertEquals(0, savedState.getFailedAttempts());
        assertEquals(savedState.getLastFailedAt().plus(LOCK_DURATION), savedState.getLockedUntil());
        assertEquals(TOKEN_VERSION + 1, savedState.getTokenVersion());
        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(userRepository).findLockedByUsername(USERNAME);
        verify(gymMetrics).countAuthenticationFailure();
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void login_wrongPasswordWhileLockedByParallelRequest_savesNothingAndThrows() {
        var user = user(0, Instant.now());
        user.getAuthenticationState().setLockedUntil(Instant.now().plus(LOCK_DURATION));
        when(authenticationManager.authenticate(AUTHENTICATION)).thenThrow(new BadCredentialsException("Wrong."));
        when(userRepository.findLockedByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () -> service.login(CREDENTIALS));

        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(userRepository).findLockedByUsername(USERNAME);
        verify(userRepository, never()).save(any());
        verify(gymMetrics).countAuthenticationFailure();
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void login_lockedUser_throwsWithoutTouchingRepository() {
        when(authenticationManager.authenticate(AUTHENTICATION)).thenThrow(new LockedException("Locked."));

        assertThrows(TooManyLoginAttemptsException.class, () -> service.login(CREDENTIALS));

        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(gymMetrics).countAuthenticationFailure();
        verifyNoInteractions(userRepository, jwtEncoder);
    }

    @Test
    void login_inactiveUser_throwsWithoutTouchingRepository() {
        when(authenticationManager.authenticate(AUTHENTICATION)).thenThrow(new DisabledException("Disabled."));

        assertThrows(InvalidCredentialsException.class, () -> service.login(CREDENTIALS));

        verify(authenticationManager).authenticate(AUTHENTICATION);
        verify(gymMetrics).countAuthenticationFailure();
        verifyNoInteractions(userRepository, jwtEncoder);
    }

    @Test
    void logout_existingUser_increasesTokenVersion() {
        var user = user(0, null);
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.of(user));

        service.logout(USER_ID);

        verify(userRepository).save(userCaptor.capture());
        var savedUser = userCaptor.getValue();
        var savedState = savedUser.getAuthenticationState();
        assertEquals(USER_ID, savedUser.getId());
        assertEquals(TOKEN_VERSION + 1, savedState.getTokenVersion());
        verify(userRepository).findLockedById(USER_ID);
    }

    @Test
    void logout_missingUser_throwsAndSavesNothing() {
        when(userRepository.findLockedById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> service.logout(USER_ID));

        verify(userRepository).findLockedById(USER_ID);
        verify(userRepository, never()).save(any());
    }
}
