package gym.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Set;

public record UpdateAssignedTrainers(
        @NotNull(message = "Trainer ids are required.")
        Set<@NotNull(message = "Trainer id must not be null.")
            @Positive(message = "Trainer id must be positive.") Long> trainerIds) {
}
