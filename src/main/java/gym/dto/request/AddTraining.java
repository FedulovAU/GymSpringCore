package gym.dto.request;

import java.time.LocalDateTime;

public record AddTraining(
        Long traineeId,
        Long trainerId,
        String trainingName,
        LocalDateTime trainingDate,
        int trainingDurationMinutes) {
}
