package gym.dto.response;

import gym.enums.TrainingType;

public record TrainingTypeReference(
        long id,
        TrainingType trainingType) {
}
