package gym.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public record ValidationConfigurationProperties(
        @Value("${validation.training-duration-minutes-min}") int trainingDurationMinutesMin,
        @Value("${validation.schedule-gap-minutes-min}") int scheduleGapMinutesMin,
        @Value("${validation.min-trainee-age}") int minTraineeAge,
        @Value("${validation.password-min-length}") int passwordMinLength,
        @Value("${validation.password-max-length}") int passwordMaxLength) {
}
