package gym.dto.request;

import gym.configuration.openapi.ApiDescriptions;
import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateTrainer(
        @Schema(description = ApiDescriptions.FIRST_NAME, requiredMode = Schema.RequiredMode.REQUIRED, example = "Anna")
        @PersonName(field = "First name")
        String firstName,

        @Schema(description = ApiDescriptions.LAST_NAME, requiredMode = Schema.RequiredMode.REQUIRED, example = "Lee")
        @PersonName(field = "Last name")
        String lastName,

        @Schema(description = ApiDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType specialization) {
}
