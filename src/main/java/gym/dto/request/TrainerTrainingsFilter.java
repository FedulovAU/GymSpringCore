package gym.dto.request;

import gym.service.validation.PersonName;
import gym.service.validation.ValidPeriod;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

@ValidPeriod
public record TrainerTrainingsFilter(
        @NotBlank(message = "Trainer username is required.") String trainerUsername,
        LocalDate fromDate,
        LocalDate toDate,
        @PersonName(field = "Trainee name", required = false) String traineeName) implements Period {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
