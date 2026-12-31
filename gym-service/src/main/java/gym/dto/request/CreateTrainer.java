package gym.dto.request;

import gym.configuration.openapi.ApiDescriptions;
import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CreateTrainer(
        @Schema(description = ApiDescriptions.FIRST_NAME, requiredMode = Schema.RequiredMode.REQUIRED, example = "Ryan")
        @PersonName(field = "First name")
        String firstName,

        @Schema(description = ApiDescriptions.LAST_NAME,
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "Walker")
        @PersonName(field = "Last name")
        String lastName,

        @Schema(description = ApiDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        @NotNull(message = "Specialization is required.")
        TrainingType specialization) {
}
