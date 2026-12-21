package gym.repository;

import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

@RepositoryIT
class DatabaseHealthRepositoryIT {

    private static final Set<String> TABLES =
            Set.of(
                    "users",
                    "authentication_state",
                    "training_type",
                    "trainee",
                    "trainer",
                    "assigned_trainers",
                    "training");

    private final DatabaseHealthRepository databaseHealthRepository;

    DatabaseHealthRepositoryIT(DatabaseHealthRepository databaseHealthRepository) {
        this.databaseHealthRepository = databaseHealthRepository;
    }

    @Test
    void findTableNames_createdSchema_returnsEveryTable() {
        assertEquals(TABLES, Set.copyOf(databaseHealthRepository.findTableNames()));
    }

    @Test
    void countTrainingTypes_createdSchema_countsEveryType() {
        assertEquals(TrainingType.values().length, databaseHealthRepository.countTrainingTypes());
    }

    @Test
    void ping_availableDatabase_succeeds() {
        assertDoesNotThrow(databaseHealthRepository::ping);
    }
}
