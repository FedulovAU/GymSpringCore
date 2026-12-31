package gym.integration;

import gym.repository.DatabaseHealthRepository;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.jdbc.Sql;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest
@Import({PostgresTestConfiguration.class, DatabaseHealthRepository.class})
@ActiveProfiles("test")
@Sql("/clean.sql")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
public @interface RepositoryIT {
}
