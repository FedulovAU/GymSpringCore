package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

public record TrainingTypeReference(
        @Schema(description = ApiDescriptions.TRAINING_TYPE_ID, example = "2")
        long id,

        @Schema(description = ApiDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType trainingType) {
}
