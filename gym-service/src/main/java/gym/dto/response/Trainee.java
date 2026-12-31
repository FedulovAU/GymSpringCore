package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record Trainee(
        @Schema(description = ApiDescriptions.RETURNED_TRAINEE_ID, example = "1")
        long id,

        @Schema(description = ApiDescriptions.RETURNED_USERNAME, example = "John_Smith")
        String username,

        @Schema(description = ApiDescriptions.RETURNED_FIRST_NAME, example = "John")
        String firstName,

        @Schema(description = ApiDescriptions.RETURNED_LAST_NAME, example = "Smith")
        String lastName,

        @Schema(description = ApiDescriptions.BIRTH_DATE, example = "1990-05-17")
        LocalDate dateOfBirth,

        @Schema(description = ApiDescriptions.RETURNED_ADDRESS, example = "12 Oak St")
        String address,

        @Schema(description = ApiDescriptions.ASSIGNED_TRAINERS, example = ApiDescriptions.TRAINERS_EXAMPLE)
        List<Trainer> trainers) {
}
