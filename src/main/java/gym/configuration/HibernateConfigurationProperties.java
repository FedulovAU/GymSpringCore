package gym.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("hibernate")
public record HibernateConfigurationProperties(
        String entityPackage,
        String databaseAction,
        String physicalNamingStrategy) {
}
