package gym.dto.response;

import gym.configuration.openapi.description.SchemaExamples;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainers(
        @Schema(description = "List of trainers.", example = SchemaExamples.TRAINERS)
        List<Trainer> trainers) {
}
