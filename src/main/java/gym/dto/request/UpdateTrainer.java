package gym.dto.request;

import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateTrainer(
        @Schema(description = "Letters only.", requiredMode = Schema.RequiredMode.REQUIRED, example = "Anna")
        @PersonName(field = "First name") String firstName,
        @Schema(description = "Letters only.", requiredMode = Schema.RequiredMode.REQUIRED, example = "Lee")
        @PersonName(field = "Last name") String lastName,
        @Schema(example = "CROSSFIT")
        TrainingType specialization) {
}
