package gym.dto.request;

import gym.configuration.openapi.description.RequestDescriptions;
import gym.configuration.openapi.description.SharedDescriptions;
import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import gym.service.validation.ValidPeriod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

@ValidPeriod
public record TraineeTrainingsFilter(
        @Schema(description = RequestDescriptions.USERNAME, example = "John_Smith")
        @NotBlank(message = "Trainee username is required.")
        String traineeUsername,

        @Schema(description = RequestDescriptions.FROM_DATE, example = "2026-12-01")
        LocalDate fromDate,

        @Schema(description = RequestDescriptions.TO_DATE, example = "2026-12-31")
        LocalDate toDate,

        @Schema(description = RequestDescriptions.FIRST_OR_LAST_NAME, example = "Anna")
        @PersonName(field = "Trainer name", required = false)
        String trainerName,

        @Schema(description = SharedDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType trainingType) implements Period {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
