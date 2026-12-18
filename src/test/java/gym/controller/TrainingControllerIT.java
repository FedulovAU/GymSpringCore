package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.AddTraining;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestEntities;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static gym.integration.ProblemMatchers.problem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerIT
class TrainingControllerIT {

    private static final String TRAINER_USERNAME = "Anna_Lee";
    private static final String OTHER_TRAINER_USERNAME = "Mark_Brown";
    private static final String TRAINEE_USERNAME = "John_Smith";
    private static final String TRAINING_NAME = "Morning WOD";
    private static final LocalDateTime TRAINING_DATE = LocalDate.now().plusDays(7).atTime(9, 0);

    private final ApiClient apiClient;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;

    private TraineeEntity trainee;
    private TrainerEntity trainer;
    private TrainerEntity otherTrainer;

    TrainingControllerIT(
            ApiClient apiClient,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository) {
        this.apiClient = apiClient;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
    }

    @BeforeEach
    void setUp() {
        trainer = trainerRepository.save(TestEntities.trainer("Anna", "Lee", TestEntities.crossfit()));
        otherTrainer = trainerRepository.save(TestEntities.trainer("Mark", "Brown", TestEntities.fitness()));
        var john = TestEntities.trainee("John", "Smith");
        john.getTrainers().add(trainer);
        trainee = traineeRepository.save(john);
    }

    @Test
    void add_assignedTrainer_savesTraining() throws Exception {
        var token = apiClient.login(TRAINER_USERNAME);

        apiClient.sendAs(token, HttpMethod.POST, "/trainings", addTraining(trainer, TRAINING_DATE))
                .andExpect(status().isOk());

        var trainings = trainingRepository.findAllByTrainee(trainee);
        assertEquals(1, trainings.size());
        var saved = trainings.getFirst();
        assertEquals(TRAINING_NAME, saved.getTrainingName());
        assertEquals(TRAINING_DATE, saved.getTrainingDate());
        assertEquals(TestEntities.DURATION_MINUTES, saved.getTrainingDurationMinutes());
        assertEquals(trainer, saved.getTrainer());
        assertEquals(TestEntities.crossfit(), saved.getTrainingType());
    }

    @Test
    void add_overlappingTraining_returnsConflictAndSavesNothing() throws Exception {
        trainingRepository.save(TestEntities.training(trainee, trainer, "Existing WOD", TRAINING_DATE));
        var token = apiClient.login(TRAINER_USERNAME);
        var request = addTraining(trainer, TRAINING_DATE.plusMinutes(30));

        apiClient.sendAs(token, HttpMethod.POST, "/trainings", request)
                .andExpect(problem(HttpStatus.CONFLICT, "training-cannot-be-scheduled"));

        assertEquals(1, trainingRepository.count());
    }

    @Test
    void add_notAssignedTrainer_returnsConflictAndSavesNothing() throws Exception {
        var token = apiClient.login(OTHER_TRAINER_USERNAME);

        apiClient.sendAs(token, HttpMethod.POST, "/trainings", addTraining(otherTrainer, TRAINING_DATE))
                .andExpect(problem(HttpStatus.CONFLICT, "training-cannot-be-scheduled"))
                .andExpect(jsonPath("$.detail").value("Trainer is not assigned to the trainee."));

        assertEquals(0, trainingRepository.count());
    }

    @Test
    void add_callerIsTrainee_returnsForbiddenAndSavesNothing() throws Exception {
        var token = apiClient.login(TRAINEE_USERNAME);

        apiClient.sendAs(token, HttpMethod.POST, "/trainings", addTraining(trainer, TRAINING_DATE))
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));

        assertEquals(0, trainingRepository.count());
    }

    @Test
    void getTrainingTypes_callerIsTrainee_returnsEveryType() throws Exception {
        var token = apiClient.login(TRAINEE_USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainings/training-types")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainingTypes.length()").value(3))
                .andExpect(jsonPath("$.trainingTypes[0].id").value(1))
                .andExpect(jsonPath("$.trainingTypes[0].trainingType").value("BODY_BUILDING"));
    }

    @Test
    void getTrainingTypes_callerIsTrainer_returnsForbidden() throws Exception {
        var token = apiClient.login(TRAINER_USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainings/training-types")
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));
    }

    private AddTraining addTraining(TrainerEntity trainer, LocalDateTime date) {
        return new AddTraining(
                trainee.getId(),
                trainer.getId(),
                TRAINING_NAME,
                date,
                TestEntities.DURATION_MINUTES);
    }
}
