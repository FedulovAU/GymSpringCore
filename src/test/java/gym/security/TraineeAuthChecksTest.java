package gym.security;

import gym.service.TraineeService;
import gym.service.exception.NotProfileOwnerException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeAuthChecksTest {

    private static final Long TRAINEE_ID = 1L;
    private static final Long USER_ID = 1000L;
    private static final Long OTHER_USER_ID = 1001L;
    private static final String USERNAME = "John_Smith";

    @Mock
    private TraineeService traineeService;

    private TraineeAuthChecks authChecks;

    @BeforeEach
    void setUp() {
        authChecks = new TraineeAuthChecks(traineeService);
    }

    @Test
    void checkOwner_ownProfile_passes() {
        when(traineeService.getUserId(TRAINEE_ID)).thenReturn(USER_ID);

        assertDoesNotThrow(() -> authChecks.checkOwner(TRAINEE_ID, USER_ID));
        verify(traineeService).getUserId(TRAINEE_ID);
    }

    @Test
    void checkOwner_profileOfOtherTrainee_throws() {
        when(traineeService.getUserId(TRAINEE_ID)).thenReturn(OTHER_USER_ID);

        assertThrows(NotProfileOwnerException.class, () -> authChecks.checkOwner(TRAINEE_ID, USER_ID));
        verify(traineeService).getUserId(TRAINEE_ID);
    }

    @Test
    void checkOwnerByUsername_ownProfile_passes() {
        when(traineeService.getUserIdByUsername(USERNAME)).thenReturn(USER_ID);

        assertDoesNotThrow(() -> authChecks.checkOwnerByUsername(USERNAME, USER_ID));
        verify(traineeService).getUserIdByUsername(USERNAME);
    }

    @Test
    void checkOwnerByUsername_profileOfOtherTrainee_throws() {
        when(traineeService.getUserIdByUsername(USERNAME)).thenReturn(OTHER_USER_ID);

        assertThrows(NotProfileOwnerException.class, () -> authChecks.checkOwnerByUsername(USERNAME, USER_ID));
        verify(traineeService).getUserIdByUsername(USERNAME);
    }
}
