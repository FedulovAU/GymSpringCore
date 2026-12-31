package gym.dto.request;

import gym.configuration.openapi.ApiDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Set;

public record UpdateAssignedTrainers(
        @Schema(description = ApiDescriptions.TRAINER_IDS, example = "[2, 4]")
        @NotNull(message = "Trainer ids are required.")
        Set<@NotNull(message = "Trainer id must not be null.")
            @Positive(message = "Trainer id must be positive.")
            Long> trainerIds) {
}
