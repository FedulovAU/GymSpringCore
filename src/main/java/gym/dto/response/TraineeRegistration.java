package gym.dto.response;

import gym.dto.request.Credentials;

public record TraineeRegistration(
        Trainee trainee,
        Credentials credentials) {
}
