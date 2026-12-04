package gym.dto.response;

import gym.enums.TrainingType;

import java.util.List;

public record Trainer(
        long id,
        String username,
        String firstName,
        String lastName,
        TrainingType specialization,
        List<Trainee> trainees) {
}
