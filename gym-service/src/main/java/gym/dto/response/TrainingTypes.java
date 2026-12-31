package gym.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record TrainingTypes(
        @Schema(description = "List of training types.")
        List<TrainingTypeReference> trainingTypes) {
}
