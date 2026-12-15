package gym.service;

import gym.dto.request.Credentials;
import gym.enums.Role;
import gym.monitoring.GymMetrics;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.service.exception.AuthenticationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private static final String USERNAME = "John_Smith";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, "secret12345");
    private static final Credentials WRONG = new Credentials(USERNAME, "wrong");

    @Mock
    private TraineeRepository traineeRepository;
    @Mock
    private TrainerRepository trainerRepository;
    @Mock
    private GymMetrics gymMetrics;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService(traineeRepository, trainerRepository, gymMetrics);
    }

    @Test
    void matchesCredentials_traineePasswordMatches_returnsTrue() {
        when(traineeRepository.findCredentials(USERNAME)).thenReturn(Optional.of(CREDENTIALS));

        assertTrue(service.matchesCredentials(CREDENTIALS, Role.TRAINEE));
        verify(traineeRepository).findCredentials(USERNAME);
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void matchesCredentials_trainerPasswordMatches_returnsTrue() {
        when(trainerRepository.findCredentials(USERNAME)).thenReturn(Optional.of(CREDENTIALS));

        assertTrue(service.matchesCredentials(CREDENTIALS, Role.TRAINER));
        verify(trainerRepository).findCredentials(USERNAME);
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void matchesCredentials_wrongPassword_returnsFalse() {
        when(traineeRepository.findCredentials(USERNAME)).thenReturn(Optional.of(CREDENTIALS));

        assertFalse(service.matchesCredentials(WRONG, Role.TRAINEE));
        verify(traineeRepository).findCredentials(USERNAME);
    }

    @Test
    void matchesCredentials_userNotFound_returnsFalse() {
        when(trainerRepository.findCredentials(USERNAME)).thenReturn(Optional.empty());

        assertFalse(service.matchesCredentials(CREDENTIALS, Role.TRAINER));
        verify(trainerRepository).findCredentials(USERNAME);
    }

    @Test
    void requireValidCredentials_matching_passes() {
        when(traineeRepository.findCredentials(USERNAME)).thenReturn(Optional.of(CREDENTIALS));

        assertDoesNotThrow(() -> service.requireValidCredentials(CREDENTIALS, Role.TRAINEE));
        verify(traineeRepository).findCredentials(USERNAME);
        verifyNoInteractions(gymMetrics);
    }

    @Test
    void requireValidCredentials_notMatching_throws() {
        when(traineeRepository.findCredentials(USERNAME)).thenReturn(Optional.of(CREDENTIALS));

        assertThrows(AuthenticationException.class,
                () -> service.requireValidCredentials(WRONG, Role.TRAINEE));
        verify(traineeRepository).findCredentials(USERNAME);
        verify(gymMetrics).countAuthenticationFailure(Role.TRAINEE);
    }
}
