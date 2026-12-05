package gym.configuration;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;

@Configuration
@ComponentScan(
        basePackages = "gym",
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.REGEX, pattern = "gym\\.controller\\..*"),
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = WebConfig.class)
        })
@PropertySource(value = "classpath:application.properties")
public class AppConfig {
}
