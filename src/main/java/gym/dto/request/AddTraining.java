package gym.dto.request;

import gym.service.validation.MinTrainingDuration;
import gym.service.validation.ScheduledAhead;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record AddTraining(
        @NotNull(message = "Trainee id is required.") Long traineeId,
        @NotNull(message = "Trainer id is required.") Long trainerId,
        @NotBlank(message = "Training name must not be blank.") String trainingName,
        @NotNull(message = "Training date is required.") @ScheduledAhead LocalDateTime trainingDate,
        @MinTrainingDuration int trainingDurationMinutes) {
}
