package gym.service;

import gym.configuration.SecurityConfigurationProperties;
import gym.data.UserEntity;
import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import gym.monitoring.GymMetrics;
import gym.repository.UserRepository;
import gym.security.GymUserDetails;
import gym.security.TokenClaims;
import gym.service.exception.InvalidCredentialsException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.exception.TooManyLoginAttemptsException;
import gym.service.mapper.GymMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
public class AuthenticationService {
    private static final String REJECTED_MESSAGE =
            "Username or password is wrong, or the account is inactive.";
    private static final String LOCKED_MESSAGE = "Too many failed login attempts. Please try again later.";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtEncoder jwtEncoder;
    private final GymMapper gymMapper;
    private final GymMetrics gymMetrics;
    private final SecurityConfigurationProperties properties;
    private final AuthenticationService self;

    public AuthenticationService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtEncoder jwtEncoder,
            GymMapper gymMapper,
            GymMetrics gymMetrics,
            SecurityConfigurationProperties properties,
            @Lazy AuthenticationService self) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtEncoder = jwtEncoder;
        this.gymMapper = gymMapper;
        this.gymMetrics = gymMetrics;
        this.properties = properties;
        this.self = self;
    }

    public AccessToken login(Credentials credentials) {
        var user = authenticate(credentials);
        self.resetFailedAttempts(user.getUserId());
        var accessToken = createToken(user);
        log.info("login completed, userId={}.", user.getUserId());
        return accessToken;
    }

    @Transactional
    public void logout(Long userId) {
        UserEntity user = userRepository.findLockedById(userId)
                .orElseThrow(() -> new ProfileNotFoundException("User not found."));
        int tokenVersion = user.getAuthenticationState().getTokenVersion() + 1;
        var updatedUser = gymMapper.toUserWithTokenVersion(user, tokenVersion);
        userRepository.save(updatedUser);
        log.info("logout completed, userId={}.", userId);
    }

    @Transactional
    void recordFailure(String username) {
        userRepository.findLockedByUsername(username)
                .filter(user -> gymMapper.toUserDetails(user).isAccountNonLocked())
                .ifPresent(this::saveFailure);
    }

    @Transactional
    void resetFailedAttempts(Long userId) {
        userRepository.findLockedById(userId)
                .filter(user -> user.getAuthenticationState().getLastFailedAt() != null)
                .map(gymMapper::toUserWithoutFailedAttempts)
                .ifPresent(userRepository::save);
    }

    private GymUserDetails authenticate(Credentials credentials) {
        var authentication = UsernamePasswordAuthenticationToken.unauthenticated(
                credentials.username(), credentials.password());
        try {
            return (GymUserDetails) authenticationManager.authenticate(authentication).getPrincipal();
        } catch (BadCredentialsException exception) {
            self.recordFailure(credentials.username());
            gymMetrics.countAuthenticationFailure();
            throw new InvalidCredentialsException(REJECTED_MESSAGE);
        } catch (LockedException exception) {
            gymMetrics.countAuthenticationFailure();
            throw new TooManyLoginAttemptsException(LOCKED_MESSAGE);
        } catch (AccountStatusException exception) {
            gymMetrics.countAuthenticationFailure();
            throw new InvalidCredentialsException(REJECTED_MESSAGE);
        }
    }

    private AccessToken createToken(GymUserDetails user) {
        var issuedAt = Instant.now();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var claims = JwtClaimsSet.builder()
                .subject(user.getUserId().toString())
                .claim(TokenClaims.ROLE, user.getRole().name())
                .claim(TokenClaims.TOKEN_VERSION, user.getTokenVersion())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(properties.tokenLifetime()))
                .build();
        var token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
        return new AccessToken(token.getTokenValue(), "Bearer", properties.tokenLifetime().toSeconds());
    }

    private void saveFailure(UserEntity user) {
        var now = Instant.now();
        var state = user.getAuthenticationState();
        var lastFailedAt = state.getLastFailedAt();
        boolean isWithinWindow = lastFailedAt != null && lastFailedAt.plus(properties.attemptWindow()).isAfter(now);
        int attempts = isWithinWindow ? state.getFailedAttempts() + 1 : 1;
        boolean isLocked = attempts >= properties.maxFailedAttempts();

        var updatedUser = isLocked
                ? gymMapper.toLockedUser(user, now, now.plus(properties.lockDuration()), state.getTokenVersion() + 1)
                : gymMapper.toUserWithFailedAttempts(user, attempts, now);
        userRepository.save(updatedUser);
        log.info("recordFailure completed, userId={}, isLocked={}.", user.getId(), isLocked);
    }
}
