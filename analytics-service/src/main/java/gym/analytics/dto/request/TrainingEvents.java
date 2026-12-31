package gym.analytics.dto.request;

import gym.analytics.configuration.openapi.description.SchemaExamples;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record TrainingEvents(
        @Schema(description = "Trainings to apply, in one call.", example = SchemaExamples.TRAINING_EVENTS)
        @NotEmpty(message = "At least one training is required.")
        @Valid
        List<TrainingEvent> trainings) {
}
