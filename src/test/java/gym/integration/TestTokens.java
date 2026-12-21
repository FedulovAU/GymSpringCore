package gym.integration;

import gym.data.UserEntity;
import gym.security.TokenClaims;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;

@TestComponent
public class TestTokens {
    private static final Duration LIFETIME = Duration.ofMinutes(15);

    private final JwtEncoder jwtEncoder;

    public TestTokens(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    public String accessToken(UserEntity user) {
        var issuedAt = Instant.now();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim(TokenClaims.ROLE, user.getRole().name())
                .claim(TokenClaims.TOKEN_VERSION, user.getAuthenticationState().getTokenVersion())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(LIFETIME))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
