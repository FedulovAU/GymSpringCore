package gym.monitoring;

import gym.configuration.DatabaseHealthConfigurationProperties;
import gym.repository.DatabaseHealthRepository;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class DatabaseResponseTimeHealthIndicator extends AbstractHealthIndicator {
    private final DatabaseHealthRepository databaseHealthRepository;
    private final DatabaseHealthConfigurationProperties properties;

    public DatabaseResponseTimeHealthIndicator(
            DatabaseHealthRepository databaseHealthRepository,
            DatabaseHealthConfigurationProperties properties) {
        super("Database response time health check failed.");
        this.databaseHealthRepository = databaseHealthRepository;
        this.properties = properties;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        var startedAt = System.nanoTime();
        databaseHealthRepository.ping();
        var responseTime = Duration.ofNanos(System.nanoTime() - startedAt);
        var isFastEnough = responseTime.compareTo(properties.responseTimeMax()) <= 0;

        builder.status(isFastEnough ? Status.UP : Status.DOWN)
                .withDetail("responseTimeMs", responseTime.toMillis())
                .withDetail("responseTimeMaxMs", properties.responseTimeMax().toMillis());
    }
}
