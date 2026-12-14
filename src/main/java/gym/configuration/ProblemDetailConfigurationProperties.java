package gym.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public record ProblemDetailConfigurationProperties(
        @Value("${problem-detail.type-base-uri}") URI typeBaseUri) {
}
