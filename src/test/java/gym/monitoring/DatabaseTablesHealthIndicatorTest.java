package gym.monitoring;

import gym.repository.DatabaseHealthRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Status;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseTablesHealthIndicatorTest {

    private static final List<String> ALL_TABLES = List.of(
            "users", "authentication_state", "trainee", "trainer", "training", "training_type", "assigned_trainers");
    private static final List<String> INCOMPLETE_TABLES = List.of("users", "trainee", "trainer", "training");

    @Mock
    private DatabaseHealthRepository databaseHealthRepository;

    private DatabaseTablesHealthIndicator indicator;

    @BeforeEach
    void setUp() {
        indicator = new DatabaseTablesHealthIndicator(databaseHealthRepository);
    }

    @Test
    void health_allTablesExist_returnsUp() {
        when(databaseHealthRepository.findTableNames()).thenReturn(ALL_TABLES);

        assertEquals(Status.UP, indicator.health().getStatus());
        verify(databaseHealthRepository).findTableNames();
    }

    @Test
    void health_tablesMissing_returnsDownWithMissingTables() {
        when(databaseHealthRepository.findTableNames()).thenReturn(INCOMPLETE_TABLES);

        var health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        var missingTables = List.of("authentication_state", "training_type", "assigned_trainers");
        assertEquals(missingTables, health.getDetails().get("missingTables"));
        verify(databaseHealthRepository).findTableNames();
    }
}
