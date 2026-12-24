package gym.security;

import gym.service.TrainerService;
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
class TrainerAuthChecksTest {

    private static final Long TRAINER_ID = 1L;
    private static final Long USER_ID = 1000L;
    private static final Long OTHER_USER_ID = 1001L;

    @Mock
    private TrainerService trainerService;

    private TrainerAuthChecks authChecks;

    @BeforeEach
    void setUp() {
        authChecks = new TrainerAuthChecks(trainerService);
    }

    @Test
    void checkOwner_ownProfile_passes() {
        when(trainerService.getUserId(TRAINER_ID)).thenReturn(USER_ID);

        assertDoesNotThrow(() -> authChecks.checkOwner(TRAINER_ID, USER_ID));
        verify(trainerService).getUserId(TRAINER_ID);
    }

    @Test
    void checkOwner_profileOfOtherTrainer_throws() {
        when(trainerService.getUserId(TRAINER_ID)).thenReturn(OTHER_USER_ID);

        assertThrows(NotProfileOwnerException.class, () -> authChecks.checkOwner(TRAINER_ID, USER_ID));
        verify(trainerService).getUserId(TRAINER_ID);
    }
}
