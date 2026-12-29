package gym.service.event;

import gym.client.dto.TrainingEvents;

public record TrainingsDeletedEvent(String accessToken, String traceId, TrainingEvents trainings) {
}
