package gym.dto.request;

import gym.service.validation.MinTrainingDuration;
import gym.service.validation.ScheduledAhead;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record AddTraining(
        @Schema(description = "Must be active.", example = "1")
        @NotNull(message = "Trainee id is required.") Long traineeId,
        @Schema(description = "Must be active and assigned to the trainee.", example = "3")
        @NotNull(message = "Trainer id is required.") Long trainerId,
        @Schema(example = "Evening run")
        @NotBlank(message = "Training name must not be blank.") String trainingName,
        @Schema(description = "Local date and time, without a time zone.", example = "2030-01-15T18:00:00")
        @NotNull(message = "Training date is required.") @ScheduledAhead LocalDateTime trainingDate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "45")
        @MinTrainingDuration int trainingDurationMinutes) {
}
