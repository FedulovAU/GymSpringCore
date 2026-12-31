package gym.dto.request;

import gym.configuration.openapi.description.RequestDescriptions;
import gym.configuration.openapi.description.SharedDescriptions;
import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateTrainer(
        @Schema(description = RequestDescriptions.FIRST_NAME,
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "Anna")
        @PersonName(field = "First name")
        String firstName,

        @Schema(description = RequestDescriptions.LAST_NAME,
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "Lee")
        @PersonName(field = "Last name")
        String lastName,

        @Schema(description = SharedDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType specialization) {
}
