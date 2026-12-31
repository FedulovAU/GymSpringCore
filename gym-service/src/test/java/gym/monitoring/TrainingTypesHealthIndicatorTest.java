package gym.monitoring;

import gym.repository.DatabaseHealthRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypesHealthIndicatorTest {

    @Mock
    private DatabaseHealthRepository databaseHealthRepository;

    private TrainingTypesHealthIndicator indicator;

    @BeforeEach
    void setUp() {
        indicator = new TrainingTypesHealthIndicator(databaseHealthRepository);
    }

    @Test
    void health_trainingTypeExists_returnsUp() {
        when(databaseHealthRepository.countTrainingTypes()).thenReturn(1L);

        assertEquals(Status.UP, indicator.health().getStatus());
        verify(databaseHealthRepository).countTrainingTypes();
    }

    @Test
    void health_noTrainingTypes_returnsDown() {
        when(databaseHealthRepository.countTrainingTypes()).thenReturn(0L);

        assertEquals(Status.DOWN, indicator.health().getStatus());
        verify(databaseHealthRepository).countTrainingTypes();
    }
}
