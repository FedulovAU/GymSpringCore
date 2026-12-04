package gym.dto.request;

import gym.enums.TrainingType;
import gym.service.validation.PersonName;
import jakarta.validation.constraints.NotNull;

public record CreateTrainer(
        @PersonName(field = "First name") String firstName,
        @PersonName(field = "Last name") String lastName,
        @NotNull(message = "Specialization is required.") TrainingType specialization) {
}
