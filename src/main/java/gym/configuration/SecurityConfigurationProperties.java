package gym.configuration;

import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("security")
public record SecurityConfigurationProperties(
        @Size(min = 32, message = "JWT secret must be at least 32 characters long.") String jwtSecret,
        Duration tokenLifetime,
        int maxFailedAttempts,
        Duration attemptWindow,
        Duration lockDuration) {
}
