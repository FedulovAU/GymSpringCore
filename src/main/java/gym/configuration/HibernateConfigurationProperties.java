package gym.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public record HibernateConfigurationProperties(
        @Value("${hibernate.entity-package}") String entityPackage,
        @Value("${db.driver}") String driverClassName,
        @Value("${db.url}") String url,
        @Value("${db.user}") String username,
        @Value("${db.password}") String password,
        @Value("${hibernate.hbm2ddl.database-action}") String databaseAction,
        @Value("${hibernate.physical-naming-strategy}") String physicalNamingStrategy) {
}
