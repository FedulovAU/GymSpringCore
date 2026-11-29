package gym.dto.request;

import java.util.Set;

public record UpdateAssignedTrainers(
        long traineeId,
        Set<Long> trainerIds) {
}
