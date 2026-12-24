package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import gym.enums.TrainingType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainer(
        @Schema(description = ApiDescriptions.RETURNED_TRAINER_ID, example = "2")
        long id,

        @Schema(description = ApiDescriptions.RETURNED_USERNAME, example = "Anna_Lee")
        String username,

        @Schema(description = ApiDescriptions.RETURNED_FIRST_NAME, example = "Anna")
        String firstName,

        @Schema(description = ApiDescriptions.RETURNED_LAST_NAME, example = "Lee")
        String lastName,

        @Schema(description = ApiDescriptions.TRAINING_TYPE, example = "CROSSFIT")
        TrainingType specialization,

        @Schema(description = ApiDescriptions.ASSIGNED_TRAINEES, example = ApiDescriptions.TRAINEES_EXAMPLE)
        List<Trainee> trainees) {
}
