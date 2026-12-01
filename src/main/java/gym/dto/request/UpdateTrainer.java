package gym.dto.request;

import gym.enums.TrainingType;

public record UpdateTrainer(
        long userId,
        String firstName,
        String lastName,
        TrainingType specialization) {
}
