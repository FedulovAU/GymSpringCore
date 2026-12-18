package gym.security;

import gym.repository.UserRepository;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.BearerTokenErrors;
import org.springframework.stereotype.Component;

@Component
public class ActiveTokenValidator implements OAuth2TokenValidator<Jwt> {
    private final UserRepository userRepository;

    public ActiveTokenValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Long userId = Long.valueOf(token.getSubject());
        Long tokenVersion = token.getClaim(TokenClaims.TOKEN_VERSION);
        return userRepository.existsActiveByIdAndTokenVersion(userId, tokenVersion.intValue())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(BearerTokenErrors.invalidToken("Token is revoked."));
    }
}
