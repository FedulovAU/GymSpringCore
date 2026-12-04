package gym.dto.request;

import gym.enums.TrainingType;
import gym.service.validation.PersonName;

public record UpdateTrainer(
        long userId,
        @PersonName(field = "First name") String firstName,
        @PersonName(field = "Last name") String lastName,
        TrainingType specialization) {
}
