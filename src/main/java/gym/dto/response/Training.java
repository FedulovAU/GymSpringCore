package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record Training(
        @Schema(description = ApiDescriptions.TRAINING_ID, example = "3")
        long id,

        @Schema(description = ApiDescriptions.TRAINEE, example = ApiDescriptions.TRAINEE_EXAMPLE)
        Trainee trainee,

        @Schema(description = ApiDescriptions.TRAINER, example = ApiDescriptions.TRAINER_EXAMPLE)
        Trainer trainer,

        @Schema(description = ApiDescriptions.RETURNED_TRAINING_NAME, example = "Morning WOD")
        String trainingName,

        @Schema(description = ApiDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType trainingType,

        @Schema(description = ApiDescriptions.TRAINING_DATE_TIME, example = "2026-12-01T09:00:00")
        LocalDateTime trainingDate,

        @Schema(description = ApiDescriptions.TRAINING_DURATION, example = "60")
        int trainingDurationMinutes) {
}
