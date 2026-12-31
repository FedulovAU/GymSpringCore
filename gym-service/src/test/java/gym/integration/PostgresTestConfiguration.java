package gym.integration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {
    private static final String IMAGE = "postgres:19";
    private static final String SCHEMA_SOURCE = "../db/01_schema.sql";
    private static final String SCHEMA_TARGET = "/docker-entrypoint-initdb.d/01_schema.sql";

    @Bean
    @ServiceConnection
    public PostgreSQLContainer postgresContainer() {
        var schema = MountableFile.forHostPath(SCHEMA_SOURCE);
        return new PostgreSQLContainer(IMAGE).withCopyFileToContainer(schema, SCHEMA_TARGET);
    }
}
