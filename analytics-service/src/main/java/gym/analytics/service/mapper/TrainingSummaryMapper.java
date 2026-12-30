package gym.analytics.service.mapper;

import gym.analytics.data.TrainerSummaryEntity;
import gym.analytics.dto.request.TrainingEvent;
import org.springframework.stereotype.Component;

@Component
public class TrainingSummaryMapper {
    public TrainerSummaryEntity toTrainerSummaryEntity(TrainingEvent event) {
        var summary = new TrainerSummaryEntity();
        summary.setUsername(event.trainerUsername());
        summary.setFirstName(event.trainerFirstName());
        summary.setLastName(event.trainerLastName());
        summary.setActive(event.isActive());
        return summary;
    }

    public void updateProfile(TrainerSummaryEntity summary, TrainingEvent event) {
        summary.setFirstName(event.trainerFirstName());
        summary.setLastName(event.trainerLastName());
        summary.setActive(event.isActive());
    }
}
