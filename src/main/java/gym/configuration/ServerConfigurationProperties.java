package gym.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public record ServerConfigurationProperties(
        @Value("${server.port}") int port,
        @Value("${server.context-path}") String contextPath,
        @Value("${server.base-dir}") String baseDir) {
}
