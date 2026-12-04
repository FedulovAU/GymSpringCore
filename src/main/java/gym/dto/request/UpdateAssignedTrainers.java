package gym.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record UpdateAssignedTrainers(
        long traineeId,
        @NotNull(message = "Trainer ids are required.") Set<Long> trainerIds) {
}
