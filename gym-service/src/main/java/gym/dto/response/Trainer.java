package gym.dto.response;

import gym.configuration.openapi.description.ResponseDescriptions;
import gym.configuration.openapi.description.SchemaExamples;
import gym.configuration.openapi.description.SharedDescriptions;
import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainer(
        @Schema(description = "Trainer id.", example = "2")
        long id,

        @Schema(description = ResponseDescriptions.USERNAME, example = "Anna_Lee")
        String username,

        @Schema(description = ResponseDescriptions.FIRST_NAME, example = "Anna")
        String firstName,

        @Schema(description = ResponseDescriptions.LAST_NAME, example = "Lee")
        String lastName,

        @Schema(description = SharedDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType specialization,

        @Schema(description = "Null when the trainer is part of another response.", example = SchemaExamples.TRAINEES)
        List<Trainee> trainees) {
}
