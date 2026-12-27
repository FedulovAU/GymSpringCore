package gym.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainings(
        @Schema(description = "List of trainings.")
        List<Training> trainings) {
}
