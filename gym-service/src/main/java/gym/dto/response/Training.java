package gym.dto.response;

import gym.configuration.openapi.description.SchemaExamples;
import gym.configuration.openapi.description.SharedDescriptions;
import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record Training(
        @Schema(description = "Training id.", example = "3")
        long id,

        @Schema(description = "Trainee who attends the training.", example = SchemaExamples.TRAINEE)
        Trainee trainee,

        @Schema(description = "Trainer who leads the training.", example = SchemaExamples.TRAINER)
        Trainer trainer,

        @Schema(description = "Training name.", example = "Morning WOD")
        String trainingName,

        @Schema(description = SharedDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType trainingType,

        @Schema(description = SharedDescriptions.TRAINING_DATE_TIME, example = "2026-12-01T09:00:00")
        LocalDateTime trainingDate,

        @Schema(description = SharedDescriptions.TRAINING_DURATION, example = "60")
        int trainingDurationMinutes) {
}
