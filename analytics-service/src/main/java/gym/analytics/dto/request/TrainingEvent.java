package gym.analytics.dto.request;

import gym.analytics.configuration.openapi.description.RequestDescriptions;
import gym.analytics.enums.ActionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record TrainingEvent(
        @Schema(description = "Username of the trainer the training belongs to.", example = "Anna_Lee")
        @NotBlank(message = "Trainer username must not be blank.")
        String trainerUsername,

        @Schema(description = "Trainer's first name, stored with the summary.", example = "Anna")
        @NotBlank(message = "Trainer first name must not be blank.")
        String trainerFirstName,

        @Schema(description = "Trainer's last name, stored with the summary.", example = "Lee")
        @NotBlank(message = "Trainer last name must not be blank.")
        String trainerLastName,

        @Schema(description = "Whether the trainer profile was active when the training was recorded.",
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "true")
        @NotNull(message = "Trainer status is required.")
        Boolean isActive,

        @Schema(description = RequestDescriptions.TRAINING_DATE, example = "2030-01-15T18:00:00")
        @NotNull(message = "Training date is required.")
        LocalDateTime trainingDate,

        @Schema(description = "Length of the training in minutes.",
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "45")
        @Positive(message = "Training duration must be a positive number of minutes.")
        int trainingDurationMinutes,

        @Schema(description = RequestDescriptions.ACTION_TYPE, example = "ADD")
        @NotNull(message = "Action type is required.")
        ActionType actionType) {
}
