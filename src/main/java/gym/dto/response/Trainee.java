package gym.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record Trainee(
        @Schema(example = "1") long id,
        @Schema(example = "John_Smith") String username,
        @Schema(example = "John") String firstName,
        @Schema(example = "Smith") String lastName,
        @Schema(example = "1990-05-17") LocalDate dateOfBirth,
        @Schema(example = "12 Oak St") String address,
        @Schema(description = "Null when the trainee is part of another response.", example = Examples.TRAINERS)
        List<Trainer> trainers) {
}
