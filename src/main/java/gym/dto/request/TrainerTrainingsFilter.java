package gym.dto.request;

import gym.service.validation.PersonName;
import gym.service.validation.ValidPeriod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

@ValidPeriod
public record TrainerTrainingsFilter(
        @Schema(example = "Anna_Lee")
        @NotBlank(message = "Trainer username is required.") String trainerUsername,
        @Schema(description = "Inclusive. Must not be after `toDate`.", example = "2026-12-01")
        LocalDate fromDate,
        @Schema(description = "Inclusive.", example = "2026-12-31")
        LocalDate toDate,
        @Schema(description = "Letters only. Matches the trainee's first or last name.", example = "John")
        @PersonName(field = "Trainee name", required = false) String traineeName) implements Period {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
