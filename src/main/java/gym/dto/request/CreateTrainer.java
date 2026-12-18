package gym.dto.request;

import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CreateTrainer(
        @Schema(description = "Letters only.", requiredMode = Schema.RequiredMode.REQUIRED, example = "Ryan")
        @PersonName(field = "First name") String firstName,
        @Schema(description = "Letters only.", requiredMode = Schema.RequiredMode.REQUIRED, example = "Walker")
        @PersonName(field = "Last name") String lastName,
        @Schema(example = "CROSSFIT")
        @NotNull(message = "Specialization is required.") TrainingType specialization) {
}
