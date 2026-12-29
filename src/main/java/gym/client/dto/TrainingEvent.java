package gym.client.dto;

import gym.client.enums.ActionType;

import java.time.LocalDateTime;

public record TrainingEvent(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        Boolean isActive,
        LocalDateTime trainingDate,
        int trainingDurationMinutes,
        ActionType actionType) {
}
