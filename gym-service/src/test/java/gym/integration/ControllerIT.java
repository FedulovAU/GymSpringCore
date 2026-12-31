package gym.integration;

import gym.configuration.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class
})
@EnableConfigurationProperties({
        ProblemDetailConfigurationProperties.class,
        SecurityConfigurationProperties.class,
        CorsConfigurationProperties.class,
        ValidationConfigurationProperties.class
})
public @interface ControllerIT {
}
