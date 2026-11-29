package gym.dto.request;

import gym.enums.TrainingType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TraineeTrainingsFilter(
        String traineeUsername,
        LocalDate fromDate,
        LocalDate toDate,
        String trainerName,
        TrainingType trainingType) {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
