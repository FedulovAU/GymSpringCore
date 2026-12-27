package gym.dto.response;

import gym.configuration.openapi.description.SharedDescriptions;
import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

public record TrainingTypeReference(
        @Schema(description = "Training type id.", example = "2")
        long id,

        @Schema(description = SharedDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType trainingType) {
}
