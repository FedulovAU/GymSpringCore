package gym.dto.request;

import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import gym.service.validation.ValidPeriod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

@ValidPeriod
public record TraineeTrainingsFilter(
        @Schema(example = "John_Smith")
        @NotBlank(message = "Trainee username is required.") String traineeUsername,
        @Schema(description = "Inclusive. Must not be after `toDate`.", example = "2026-12-01")
        LocalDate fromDate,
        @Schema(description = "Inclusive.", example = "2026-12-31")
        LocalDate toDate,
        @Schema(description = "Letters only. Matches the trainer's first or last name.", example = "Anna")
        @PersonName(field = "Trainer name", required = false) String trainerName,
        @Schema(example = "CROSSFIT")
        TrainingType trainingType) implements Period {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
