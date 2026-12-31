package gym.analytics.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties("problem-detail")
public record ProblemDetailConfigurationProperties(URI typeBaseUri) {
}
