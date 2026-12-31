package gym.analytics.configuration;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties("security")
public record SecurityConfigurationProperties(
        @Size(min = 32, message = "JWT secret must be at least 32 characters long.")
        String jwtSecret,

        @NotEmpty(message = "At least one public path is required.")
        List<String> publicPaths,

        String secretAlgorithm) {
}
