package gym.service.mapper;

import gym.client.dto.TrainingEvent;
import gym.client.dto.TrainingEvents;
import gym.data.TrainingEntity;
import gym.client.enums.ActionType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AnalyticsEventMapper {
    public TrainingEvent toAddedTrainingEvent(TrainingEntity training) {
        return toTrainingEvent(training, ActionType.ADD);
    }

    public TrainingEvents toDeletedTrainingEvents(List<TrainingEntity> trainings) {
        var events = trainings.stream()
                .map(training -> toTrainingEvent(training, ActionType.DELETE))
                .toList();
        return new TrainingEvents(events);
    }

    private TrainingEvent toTrainingEvent(TrainingEntity training, ActionType actionType) {
        var trainer = training.getTrainer().getUser();
        return new TrainingEvent(
                trainer.getUsername(),
                trainer.getFirstName(),
                trainer.getLastName(),
                trainer.isActive(),
                training.getTrainingDate(),
                training.getTrainingDurationMinutes(),
                actionType);
    }
}
