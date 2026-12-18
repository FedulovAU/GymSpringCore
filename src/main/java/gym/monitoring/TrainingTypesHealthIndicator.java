package gym.monitoring;

import gym.repository.DatabaseHealthRepository;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

@Component
public class TrainingTypesHealthIndicator extends AbstractHealthIndicator {
    private final DatabaseHealthRepository databaseHealthRepository;

    public TrainingTypesHealthIndicator(DatabaseHealthRepository databaseHealthRepository) {
        super("Training types health check failed.");
        this.databaseHealthRepository = databaseHealthRepository;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        var trainingTypesCount = databaseHealthRepository.countTrainingTypes();

        builder.status(trainingTypesCount > 0 ? Status.UP : Status.DOWN)
                .withDetail("trainingTypesCount", trainingTypesCount);
    }
}
