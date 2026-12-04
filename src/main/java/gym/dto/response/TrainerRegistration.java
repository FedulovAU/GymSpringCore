package gym.dto.response;

import gym.dto.request.Credentials;

public record TrainerRegistration(
        Trainer trainer,
        Credentials credentials) {
}
