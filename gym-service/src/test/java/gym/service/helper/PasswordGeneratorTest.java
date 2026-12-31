package gym.service.helper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordGeneratorTest {

    private static final int COUNT = 10_000;
    private static final String PASSWORD = "secret12345";
    private static final String PASSWORD_HASH = "{bcrypt}hash";

    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private PasswordGenerator generator;

    @Test
    void generate_manyPasswords_encodesUniquePasswordsAndReturnsHash() {
        when(passwordEncoder.encode(any())).thenReturn(PASSWORD_HASH);

        for (int i = 0; i < COUNT; i++) {
            assertEquals(PASSWORD_HASH, generator.generate());
        }

        var passwords = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder, times(COUNT)).encode(passwords.capture());
        assertEquals(COUNT, new HashSet<>(passwords.getAllValues()).size());
    }

    @Test
    void encode_password_returnsHash() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(PASSWORD_HASH);

        assertEquals(PASSWORD_HASH, generator.encode(PASSWORD));
        verify(passwordEncoder).encode(PASSWORD);
    }

    @Test
    void matches_correctPassword_returnsTrue() {
        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH)).thenReturn(true);

        assertTrue(generator.matches(PASSWORD, PASSWORD_HASH));
        verify(passwordEncoder).matches(PASSWORD, PASSWORD_HASH);
    }

    @Test
    void matches_wrongPassword_returnsFalse() {
        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH)).thenReturn(false);

        assertFalse(generator.matches(PASSWORD, PASSWORD_HASH));
        verify(passwordEncoder).matches(PASSWORD, PASSWORD_HASH);
    }
}
