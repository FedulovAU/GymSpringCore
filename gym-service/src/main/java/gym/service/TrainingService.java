package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.request.AddTraining;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.response.Training;
import gym.dto.response.TrainingTypes;
import gym.dto.response.Trainings;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingRepository;
import gym.repository.TrainingTypeRepository;
import gym.repository.UserRepository;
import gym.service.event.TrainingAddedEvent;
import gym.service.exception.CannotScheduleTrainingException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.mapper.AnalyticsEventMapper;
import gym.service.mapper.GymMapper;
import io.micrometer.core.annotation.Timed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class TrainingService {
    private final TrainingRepository trainingRepository;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;
    private final GymMapper gymMapper;
    private final AnalyticsEventMapper analyticsEventMapper;
    private final ApplicationEventPublisher eventPublisher;

    public TrainingService(
            TrainingRepository trainingRepository,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository,
            GymMapper gymMapper,
            AnalyticsEventMapper analyticsEventMapper,
            ApplicationEventPublisher eventPublisher) {
        this.trainingRepository = trainingRepository;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
        this.gymMapper = gymMapper;
        this.analyticsEventMapper = analyticsEventMapper;
        this.eventPublisher = eventPublisher;
    }

    @Timed(value = "gym.training.scheduling", description = "Time taken to schedule a training.")
    @Transactional
    public Training addTraining(String accessToken, String traceId, AddTraining request) {
        trainerRepository.findUserIdByTrainerId(request.trainerId())
                .ifPresent(user -> userRepository.findLockedById(user.getUserId()));
        traineeRepository.findUserIdByTraineeId(request.traineeId())
                .ifPresent(user -> userRepository.findLockedById(user.getUserId()));
        TraineeEntity trainee = getActiveTrainee(request.traineeId());
        TrainerEntity trainer = getActiveTrainer(request.trainerId());
        if (!trainee.getTrainers().contains(trainer)) {
            throw new CannotScheduleTrainingException("Trainer is not assigned to the trainee.");
        }

        ensureNoOverlap(trainingRepository.findAllByTrainer(trainer), request, "Trainer");
        ensureNoOverlap(trainingRepository.findAllByTrainee(trainee), request, "Trainee");

        var training = gymMapper.toTrainingEntity(request, trainee, trainer);
        training = trainingRepository.save(training);

        var addedTraining = analyticsEventMapper.toAddedTrainingEvent(training);
        eventPublisher.publishEvent(new TrainingAddedEvent(accessToken, traceId, addedTraining));

        log.info("addTraining completed, trainingId={}, traineeId={}, trainerId={}.",
                training.getId(), trainee.getId(), trainer.getId());
        return gymMapper.toTraining(training);
    }

    @Transactional(readOnly = true)
    public Trainings getTraineeTrainings(TraineeTrainingsFilter filter) {
        var trainings = trainingRepository.findTraineeTrainings(filter);
        return gymMapper.toTrainings(trainings);
    }

    @Transactional(readOnly = true)
    public Trainings getTrainerTrainings(TrainerTrainingsFilter filter) {
        var trainings = trainingRepository.findTrainerTrainings(filter);
        return gymMapper.toTrainings(trainings);
    }

    @Transactional(readOnly = true)
    public TrainingTypes getTrainingTypes() {
        var trainingTypes = trainingTypeRepository.findAll();
        return gymMapper.toTrainingTypes(trainingTypes);
    }

    private static void ensureNoOverlap(List<TrainingEntity> existing, AddTraining request, String who) {
        LocalDateTime newStart = request.trainingDate();
        LocalDateTime newEnd = newStart.plusMinutes(request.trainingDurationMinutes());

        for (TrainingEntity training : existing) {
            LocalDateTime existingStart = training.getTrainingDate();
            LocalDateTime existingEnd = existingStart.plusMinutes(training.getTrainingDurationMinutes());

            if (newStart.isBefore(existingEnd) && newEnd.isAfter(existingStart)) {
                throw new CannotScheduleTrainingException(who + " already has a training at that time: '"
                        + training.getTrainingName() + "' (" + existingStart + " - " + existingEnd + ").");
            }
        }
    }

    private TraineeEntity getActiveTrainee(Long id) {
        TraineeEntity trainee = traineeRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        if (!trainee.getUser().isActive()) {
            throw new CannotScheduleTrainingException("Trainee is not active.");
        }
        return trainee;
    }

    private TrainerEntity getActiveTrainer(Long id) {
        TrainerEntity trainer = trainerRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
        if (!trainer.getUser().isActive()) {
            throw new CannotScheduleTrainingException("Trainer is not active.");
        }
        return trainer;
    }
}
