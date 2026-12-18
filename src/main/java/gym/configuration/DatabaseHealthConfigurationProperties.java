package gym.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("database-health")
public record DatabaseHealthConfigurationProperties(Duration responseTimeMax) {
}
