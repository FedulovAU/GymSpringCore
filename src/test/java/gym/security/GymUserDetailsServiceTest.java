package gym.security;

import gym.data.AuthenticationStateEntity;
import gym.data.UserEntity;
import gym.enums.Role;
import gym.repository.UserRepository;
import gym.service.mapper.GymMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymUserDetailsServiceTest {

    private static final String USERNAME = "John_Smith";
    private static final String PASSWORD_HASH = "{bcrypt}hash";

    @Mock
    private UserRepository userRepository;

    private GymUserDetailsService service;

    @BeforeEach
    void setUp() {
        service = new GymUserDetailsService(userRepository, new GymMapper());
    }

    private static UserEntity user() {
        var user = new UserEntity();
        user.setId(10L);
        user.setUsername(USERNAME);
        user.setPassword(PASSWORD_HASH);
        user.setRole(Role.TRAINEE);
        user.setActive(true);
        var state = new AuthenticationStateEntity();
        state.setUser(user);
        user.setAuthenticationState(state);
        return user;
    }

    @Test
    void loadUserByUsername_exists_returnsUserDetails() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user()));

        var result = service.loadUserByUsername(USERNAME);

        assertEquals(USERNAME, result.getUsername());
        assertEquals(PASSWORD_HASH, result.getPassword());
        verify(userRepository).findByUsername(USERNAME);
    }

    @Test
    void loadUserByUsername_missing_throws() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername(USERNAME));
        verify(userRepository).findByUsername(USERNAME);
    }
}
