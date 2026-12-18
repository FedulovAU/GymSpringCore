package gym.dto.response;

import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainer(
        @Schema(example = "2") long id,
        @Schema(example = "Anna_Lee") String username,
        @Schema(example = "Anna") String firstName,
        @Schema(example = "Lee") String lastName,
        @Schema(example = "CROSSFIT") TrainingType specialization,
        @Schema(description = "Null when the trainer is part of another response.", example = Examples.TRAINEES)
        List<Trainee> trainees) {
}
