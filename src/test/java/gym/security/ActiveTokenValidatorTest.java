package gym.security;

import gym.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActiveTokenValidatorTest {

    private static final Long USER_ID = 10L;
    private static final int TOKEN_VERSION = 4;

    @Mock
    private UserRepository userRepository;

    private ActiveTokenValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ActiveTokenValidator(userRepository);
    }

    private static Jwt jwt() {
        return Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject(USER_ID.toString())
                .claim(TokenClaims.TOKEN_VERSION, (long) TOKEN_VERSION)
                .build();
    }

    @Test
    void validate_currentTokenVersion_succeeds() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        assertFalse(validator.validate(jwt()).hasErrors());
        verify(userRepository).existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION);
    }

    @Test
    void validate_revokedToken_fails() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION))
                .thenReturn(false);

        assertTrue(validator.validate(jwt()).hasErrors());
        verify(userRepository).existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(USER_ID, TOKEN_VERSION);
    }
}
