package gym.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("validation")
public record ValidationConfigurationProperties(
        int trainingDurationMinutesMin,
        int scheduleGapMinutesMin,
        int minTraineeAge,
        int passwordMinLength,
        int passwordMaxLength) {
}
