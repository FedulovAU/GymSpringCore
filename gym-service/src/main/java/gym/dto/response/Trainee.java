package gym.dto.response;

import gym.configuration.openapi.description.ResponseDescriptions;
import gym.configuration.openapi.description.SchemaExamples;
import gym.configuration.openapi.description.SharedDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record Trainee(
        @Schema(description = "Trainee id.", example = "1")
        long id,

        @Schema(description = ResponseDescriptions.USERNAME, example = "John_Smith")
        String username,

        @Schema(description = ResponseDescriptions.FIRST_NAME, example = "John")
        String firstName,

        @Schema(description = ResponseDescriptions.LAST_NAME, example = "Smith")
        String lastName,

        @Schema(description = SharedDescriptions.BIRTH_DATE, example = "1990-05-17")
        LocalDate dateOfBirth,

        @Schema(description = "User's residential address. Null when not provided.", example = "12 Oak St")
        String address,

        @Schema(description = "Null when the trainee is part of another response.", example = SchemaExamples.TRAINERS)
        List<Trainer> trainers) {
}
