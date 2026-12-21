package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record TrainingTypes(
        @Schema(description = ApiDescriptions.TRAINING_TYPES)
        List<TrainingTypeReference> trainingTypes) {
}
