package gym;

import gym.configuration.AppConfig;
import gym.enums.TrainingType;
import gym.dto.request.AddTraining;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.request.UpdateTrainer;
import gym.service.TraineeService;
import gym.service.TrainerService;
import gym.service.TrainingService;
import gym.service.exception.AuthenticationException;
import gym.service.exception.CannotScheduleTrainingException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.helper.PasswordGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Slf4j
public class Program {

    private static final String SEEDED_TRAINEE = "John_Smith";
    private static final String SEEDED_TRAINEE_PASSWORD = "u1egUEoOeN";
    private static final String SEEDED_TRAINER = "Leo_Stone";
    private static final String SEEDED_TRAINER_PASSWORD = "Qm7tRv2XpL";
    private static final String SEEDED_TRAINEE_TO_DELETE = "Mia_Wong";
    private static final String SEEDED_TRAINEE_TO_DELETE_PASSWORD = "IJqEpIXZHt";

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            runUseCase(
                    context.getBean(TraineeService.class),
                    context.getBean(TrainerService.class),
                    context.getBean(TrainingService.class),
                    context.getBean(PasswordGenerator.class));
        }
    }

    private static void runUseCase(
            TraineeService traineeService,
            TrainerService trainerService,
            TrainingService trainingService,
            PasswordGenerator passwordGenerator) {
        try {
            var createTrainee = new CreateTrainee("John", "Smith", LocalDate.of(1998, 4, 12), "5 Elm St");
            var createdTrainee = traineeService.createTrainee(createTrainee);
            log.info("Created trainee, id={}, username={}.", createdTrainee.id(), createdTrainee.username());

            var createTrainer = new CreateTrainer("Tom", "Reed", TrainingType.FITNESS);
            var createdTrainer = trainerService.createTrainer(createTrainer);
            log.info("Created trainer, id={}, username={}.", createdTrainer.id(), createdTrainer.username());

            var traineeCredentials = new Credentials(SEEDED_TRAINEE, SEEDED_TRAINEE_PASSWORD);
            var trainerCredentials = new Credentials(SEEDED_TRAINER, SEEDED_TRAINER_PASSWORD);

            var wrongCredentials = new Credentials(SEEDED_TRAINEE, "wrongPassword");
            try {
                traineeService.findByUsername(wrongCredentials, SEEDED_TRAINEE);
            } catch (AuthenticationException e) {
                log.info("Profile lookup with wrong credentials rejected: {}", e.getMessage());
            }

            var trainee = traineeService.findByUsername(traineeCredentials, SEEDED_TRAINEE)
                    .orElseThrow(() -> new ProfileNotFoundException("Seeded trainee not found."));
            log.info("Trainee profile found, id={}.", trainee.id());
            var trainer = trainerService.findByUsername(trainerCredentials, SEEDED_TRAINER)
                    .orElseThrow(() -> new ProfileNotFoundException("Seeded trainer not found."));
            log.info("Trainer profile found, id={}.", trainer.id());

            String newTraineePassword = passwordGenerator.generate();
            var changeTraineePassword = new ChangePassword(trainee.id(), newTraineePassword);
            traineeService.changePassword(traineeCredentials, changeTraineePassword);
            traineeCredentials = new Credentials(SEEDED_TRAINEE, newTraineePassword);
            var updateTrainee = new UpdateTrainee(trainee.id(), null, "Smithson", null, "1 New Rd");
            traineeService.updateTrainee(traineeCredentials, updateTrainee);

            var assignTrainers = new UpdateAssignedTrainers(trainee.id(), Set.of(trainer.id()));
            traineeService.updateAssignedTrainers(traineeCredentials, assignTrainers)
                    .forEach(t -> log.info("Assigned trainer, trainerId={}.", t.id()));

            LocalDateTime nextWeek = LocalDate.now().plusWeeks(1).atTime(18, 0);
            var addTraining = new AddTraining(trainee.id(), trainer.id(), "Intro session", nextWeek, 60);
            trainingService.addTraining(trainerCredentials, addTraining);

            var traineeFilter = new TraineeTrainingsFilter(SEEDED_TRAINEE, null, null, null, null);
            trainingService.getTraineeTrainings(traineeCredentials, traineeFilter)
                    .forEach(t -> log.info("Trainee training, id={}.", t.id()));
            trainerService.getTrainersNotAssignedToTrainee(trainerCredentials, SEEDED_TRAINEE)
                    .forEach(t -> log.info("Trainer not assigned to trainee, trainerId={}.", t.id()));

            String newTrainerPassword = passwordGenerator.generate();
            var changeTrainerPassword = new ChangePassword(trainer.id(), newTrainerPassword);
            trainerService.changePassword(trainerCredentials, changeTrainerPassword);
            trainerCredentials = new Credentials(SEEDED_TRAINER, newTrainerPassword);
            var updateTrainer = new UpdateTrainer(trainer.id(), null, null, TrainingType.CROSSFIT);
            trainerService.updateTrainer(trainerCredentials, updateTrainer);

            var trainerFilter = new TrainerTrainingsFilter(SEEDED_TRAINER, null, null, "John");
            trainingService.getTrainerTrainings(trainerCredentials, trainerFilter)
                    .forEach(t -> log.info("Trainer training, id={}.", t.id()));

            log.info("Trainee active after switch: {}.", traineeService.switchActive(traineeCredentials, trainee.id()));
            try {
                traineeService.switchActive(traineeCredentials, trainee.id());
            } catch (AuthenticationException e) {
                log.info("Inactive trainee switch rejected: {}", e.getMessage());
            }
            log.info("Trainer active after switch: {}.", trainerService.switchActive(trainerCredentials, trainer.id()));

            var traineeToDeleteCredentials = new Credentials(SEEDED_TRAINEE_TO_DELETE, SEEDED_TRAINEE_TO_DELETE_PASSWORD);
            traineeService.deleteProfile(traineeToDeleteCredentials, SEEDED_TRAINEE_TO_DELETE);

        } catch (AuthenticationException e) {
            log.error("Authentication failed: {}", e.getMessage(), e);
        } catch (CannotScheduleTrainingException e) {
            log.error("Cannot schedule training: {}", e.getMessage(), e);
        } catch (ProfileNotFoundException e) {
            log.error("Profile not found: {}", e.getMessage(), e);
        } catch (RuntimeException e) {
            log.error("Unexpected error.", e);
        }
    }
}
