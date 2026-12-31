package gym.dto.request;

import gym.configuration.openapi.description.RequestDescriptions;
import gym.service.validation.PersonName;
import gym.service.validation.ValidPeriod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

@ValidPeriod
public record TrainerTrainingsFilter(
        @Schema(description = RequestDescriptions.USERNAME, example = "Anna_Lee")
        @NotBlank(message = "Trainer username is required.")
        String trainerUsername,

        @Schema(description = RequestDescriptions.FROM_DATE, example = "2026-12-01")
        LocalDate fromDate,

        @Schema(description = RequestDescriptions.TO_DATE, example = "2026-12-31")
        LocalDate toDate,

        @Schema(description = RequestDescriptions.FIRST_OR_LAST_NAME, example = "John")
        @PersonName(field = "Trainee name", required = false)
        String traineeName) implements Period {

    public LocalDateTime fromStartOfDay() {
        return fromDate == null ? null : fromDate.atStartOfDay();
    }

    public LocalDateTime toStartOfNextDay() {
        return toDate == null ? null : toDate.plusDays(1).atStartOfDay();
    }
}
