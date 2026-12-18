package gym.dto.response;

import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

public record TrainingTypeReference(
        @Schema(example = "2") long id,
        @Schema(example = "CROSSFIT") TrainingType trainingType) {
}
