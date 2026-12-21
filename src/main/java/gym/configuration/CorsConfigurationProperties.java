package gym.configuration;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties("cors")
public record CorsConfigurationProperties(
        @NotEmpty(message = "At least one allowed origin is required.")
        List<String> allowedOrigins,

        @NotEmpty(message = "At least one allowed method is required.")
        List<String> allowedMethods,

        @NotEmpty(message = "At least one allowed header is required.")
        List<String> allowedHeaders) {
}
