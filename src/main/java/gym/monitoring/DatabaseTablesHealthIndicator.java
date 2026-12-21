package gym.monitoring;

import gym.repository.DatabaseHealthRepository;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatabaseTablesHealthIndicator extends AbstractHealthIndicator {
    private static final List<String> REQUIRED_TABLES = List.of(
            "users", "authentication_state", "trainee", "trainer", "training", "training_type", "assigned_trainers");

    private final DatabaseHealthRepository databaseHealthRepository;

    public DatabaseTablesHealthIndicator(DatabaseHealthRepository databaseHealthRepository) {
        super("Database tables health check failed.");
        this.databaseHealthRepository = databaseHealthRepository;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        var existingTables = databaseHealthRepository.findTableNames();
        var missingTables = REQUIRED_TABLES.stream()
                .filter(table -> !existingTables.contains(table))
                .toList();

        builder.status(missingTables.isEmpty() ? Status.UP : Status.DOWN)
                .withDetail("missingTables", missingTables);
    }
}
