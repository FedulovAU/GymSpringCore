package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainers(
        @Schema(description = ApiDescriptions.TRAINERS, example = ApiDescriptions.TRAINERS_EXAMPLE)
        List<Trainer> trainers) {
}
