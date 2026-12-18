package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.enums.TrainingType;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestEntities;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingRepository;
import gym.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static gym.integration.ProblemMatchers.problem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerIT
class TrainerControllerIT {

    private static final String USERNAME = "Anna_Lee";
    private static final String OTHER_USERNAME = "Mark_Brown";
    private static final String TRAINEE_USERNAME = "John_Smith";
    private static final String UNKNOWN_USERNAME = "Kate_Green";
    private static final String NEW_PASSWORD = "NewSecret12345!";
    private static final String WRONG_PASSWORD = "Wrong12345!";
    private static final LocalDateTime TRAINING_DATE = LocalDateTime.of(2030, 1, 10, 9, 0);
    private static final LocalDate TRAINING_DAY = TRAINING_DATE.toLocalDate();

    private final ApiClient apiClient;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final UserRepository userRepository;

    private TraineeEntity trainee;
    private TrainerEntity trainer;
    private TrainerEntity otherTrainer;

    TrainerControllerIT(
            ApiClient apiClient,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            UserRepository userRepository) {
        this.apiClient = apiClient;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.userRepository = userRepository;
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
    void create_validRequest_createsTrainer() throws Exception {
        var request = new CreateTrainer("Sara", "Connor", TrainingType.FITNESS);

        apiClient.send(HttpMethod.POST, "/trainers", request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("Sara_Connor"))
                .andExpect(jsonPath("$.specialization").value("FITNESS"));

        var created = trainerRepository.findByUsername("Sara_Connor").orElseThrow();
        assertEquals(TrainingType.FITNESS, created.getSpecialization().getTrainingType());
        assertTrue(created.getUser().isActive());
    }

    @Test
    void create_missingSpecialization_returnsBadRequestAndCreatesNothing() throws Exception {
        var request = new CreateTrainer("Sara", "Connor", null);

        apiClient.send(HttpMethod.POST, "/trainers", request)
                .andExpect(problem(HttpStatus.BAD_REQUEST, "validation-failed"))
                .andExpect(jsonPath("$.detail").value("Specialization is required."));

        assertEquals(2, trainerRepository.count());
    }

    @Test
    void getProfile_existingTrainer_returnsProfileWithTrainees() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainers?username=" + USERNAME)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(trainer.getId()))
                .andExpect(jsonPath("$.specialization").value("CROSSFIT"))
                .andExpect(jsonPath("$.trainees.length()").value(1))
                .andExpect(jsonPath("$.trainees[0].username").value(TRAINEE_USERNAME));
    }

    @Test
    void getProfile_unknownUsername_returnsNotFound() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainers?username=" + UNKNOWN_USERNAME)
                .andExpect(problem(HttpStatus.NOT_FOUND, "profile-not-found"));
    }

    @Test
    void update_ownProfile_savesChanges() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);

        apiClient.sendAs(token, HttpMethod.PUT, "/trainers/" + trainer.getId(), request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Annie"))
                .andExpect(jsonPath("$.specialization").value("BODY_BUILDING"));

        var updated = trainerRepository.findByUsername(USERNAME).orElseThrow();
        assertEquals("Annie", updated.getUser().getFirstName());
        assertEquals("Stone", updated.getUser().getLastName());
        assertEquals(TrainingType.BODY_BUILDING, updated.getSpecialization().getTrainingType());
    }

    @Test
    void update_profileOfOtherTrainer_returnsForbiddenAndUpdatesNothing() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);

        apiClient.sendAs(token, HttpMethod.PUT, "/trainers/" + otherTrainer.getId(), request)
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));

        var unchanged = trainerRepository.findByUsername(OTHER_USERNAME).orElseThrow();
        assertEquals("Mark", unchanged.getUser().getFirstName());
        assertEquals(TrainingType.FITNESS, unchanged.getSpecialization().getTrainingType());
    }

    @Test
    void changePassword_correctCurrentPassword_allowsLoginWithNewPassword() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainers/" + trainer.getId() + "/password", request)
                .andExpect(status().isOk());

        apiClient.send(HttpMethod.POST, "/auth/login", new Credentials(USERNAME, NEW_PASSWORD))
                .andExpect(status().isOk());
        apiClient.send(HttpMethod.POST, "/auth/login", new Credentials(USERNAME, TestEntities.PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePassword_wrongCurrentPassword_returnsBadRequest() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new ChangePassword(WRONG_PASSWORD, NEW_PASSWORD);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainers/" + trainer.getId() + "/password", request)
                .andExpect(problem(HttpStatus.BAD_REQUEST, "incorrect-current-password"));
    }

    @Test
    void switchActive_activeTrainer_deactivatesAndRevokesToken() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainers/" + trainer.getId() + "/switch-active")
                .andExpect(status().isOk());

        assertFalse(userRepository.findByUsername(USERNAME).orElseThrow().isActive());
        apiClient.sendAs(token, HttpMethod.GET, "/trainers?username=" + USERNAME)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-required"));
    }

    @Test
    void switchActive_otherTrainer_returnsForbiddenAndKeepsActive() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainers/" + otherTrainer.getId() + "/switch-active")
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));

        assertTrue(userRepository.findByUsername(OTHER_USERNAME).orElseThrow().isActive());
    }

    @Test
    void getNotAssignedToTrainee_oneTrainerAssigned_returnsOtherTrainer() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainers/not-assigned?traineeUsername=" + TRAINEE_USERNAME)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainers.length()").value(1))
                .andExpect(jsonPath("$.trainers[0].username").value(OTHER_USERNAME));
    }

    @Test
    void getNotAssignedToTrainee_unknownTrainee_returnsNotFound() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainers/not-assigned?traineeUsername=" + UNKNOWN_USERNAME)
                .andExpect(problem(HttpStatus.NOT_FOUND, "profile-not-found"));
    }

    @Test
    void getTrainings_periodFilter_returnsMatchingTrainings() throws Exception {
        trainingRepository.save(TestEntities.training(trainee, trainer, "Morning WOD", TRAINING_DATE));
        trainingRepository.save(TestEntities.training(trainee, trainer, "Late WOD", TRAINING_DATE.plusDays(1)));
        var token = apiClient.login(USERNAME);
        var filter = new TrainerTrainingsFilter(USERNAME, TRAINING_DAY, TRAINING_DAY, null);

        apiClient.sendAs(token, HttpMethod.POST, "/trainers/trainings", filter)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainings.length()").value(1))
                .andExpect(jsonPath("$.trainings[0].trainingName").value("Morning WOD"))
                .andExpect(jsonPath("$.trainings[0].trainee.username").value(TRAINEE_USERNAME));
    }

    @Test
    void getTrainings_callerIsTrainee_returnsForbidden() throws Exception {
        var token = apiClient.login(TRAINEE_USERNAME);
        var filter = new TrainerTrainingsFilter(USERNAME, null, null, null);

        apiClient.sendAs(token, HttpMethod.POST, "/trainers/trainings", filter)
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));
    }
}
