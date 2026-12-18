package gym.dto.response;

import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record Training(
        @Schema(example = "3") long id,
        @Schema(example = Examples.TRAINEE) Trainee trainee,
        @Schema(example = Examples.TRAINER) Trainer trainer,
        @Schema(example = "Morning WOD") String trainingName,
        @Schema(example = "CROSSFIT") TrainingType trainingType,
        @Schema(description = "Local date and time, without a time zone.", example = "2026-12-01T09:00:00")
        LocalDateTime trainingDate,
        @Schema(example = "60") int trainingDurationMinutes) {
}
