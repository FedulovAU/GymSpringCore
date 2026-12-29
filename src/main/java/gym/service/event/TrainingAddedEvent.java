package gym.service.event;

import gym.client.dto.TrainingEvent;

public record TrainingAddedEvent(String accessToken, String traceId, TrainingEvent training) {
}
