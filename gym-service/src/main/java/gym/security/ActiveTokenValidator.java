package gym.security;

import gym.repository.AuthenticationStateRepository;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.BearerTokenErrors;
import org.springframework.stereotype.Component;

@Component
public class ActiveTokenValidator implements OAuth2TokenValidator<Jwt> {
    private final AuthenticationStateRepository authenticationStateRepository;

    public ActiveTokenValidator(AuthenticationStateRepository authenticationStateRepository) {
        this.authenticationStateRepository = authenticationStateRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Long userId = Long.valueOf(token.getSubject());
        int tokenVersion = token.<Long>getClaim(TokenClaims.TOKEN_VERSION).intValue();
        return authenticationStateRepository.existsByUserIdAndTokenVersion(userId, tokenVersion)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(BearerTokenErrors.invalidToken("Token is revoked."));
    }
}
