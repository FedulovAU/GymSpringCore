package gym.analytics.service;

import gym.analytics.dto.request.TrainingEvent;
import gym.analytics.dto.request.TrainingEvents;
import gym.analytics.enums.ActionType;
import gym.analytics.repository.TrainerSummaryRepository;
import gym.analytics.service.mapper.TrainingSummaryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Year;

@Slf4j
@Service
public class TrainingSummaryService {
    private final TrainerSummaryRepository trainerSummaryRepository;
    private final TrainingSummaryMapper trainingSummaryMapper;

    public TrainingSummaryService(
            TrainerSummaryRepository trainerSummaryRepository,
            TrainingSummaryMapper trainingSummaryMapper) {
        this.trainerSummaryRepository = trainerSummaryRepository;
        this.trainingSummaryMapper = trainingSummaryMapper;
    }

    public void recordTraining(TrainingEvent event) {
        applyEvent(event);
        log.info("recordTraining completed, action={}, trainingDate={}, durationMinutes={}.",
                event.actionType(), event.trainingDate(), event.trainingDurationMinutes());
    }

    public void recordTrainings(TrainingEvents request) {
        request.trainings().forEach(this::applyEvent);
        log.info("recordTrainings completed, trainings={}.", request.trainings().size());
    }

    private void applyEvent(TrainingEvent event) {
        if (event.actionType() == ActionType.DELETE
                && trainerSummaryRepository.findByUsername(event.trainerUsername()).isEmpty()) {
            log.warn("No summary is recorded for the trainer, nothing to deduct, trainingDate={}.",
                    event.trainingDate());
            return;
        }

        var summary = trainerSummaryRepository.save(trainingSummaryMapper.toTrainerSummaryEntity(event));
        trainingSummaryMapper.updateProfile(summary, event);

        var minutes = event.actionType() == ActionType.ADD
                ? event.trainingDurationMinutes()
                : -event.trainingDurationMinutes();

        trainerSummaryRepository.addDurationMinutes(
                summary,
                Year.of(event.trainingDate().getYear()),
                event.trainingDate().getMonth(),
                minutes);
    }
}
