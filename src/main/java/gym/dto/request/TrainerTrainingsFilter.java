package gym.dto.request;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TrainerTrainingsFilter(
        String trainerUsername,
        LocalDate fromDate,
        LocalDate toDate,
        String traineeName) {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
