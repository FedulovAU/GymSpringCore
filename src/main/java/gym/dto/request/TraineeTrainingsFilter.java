package gym.dto.request;

import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import gym.service.validation.ValidPeriod;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

@ValidPeriod
public record TraineeTrainingsFilter(
        @NotBlank(message = "Trainee username is required.") String traineeUsername,
        LocalDate fromDate,
        LocalDate toDate,
        @PersonName(field = "Trainer name", required = false) String trainerName,
        TrainingType trainingType) implements Period {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
