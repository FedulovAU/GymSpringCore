package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.Credentials;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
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
import java.util.List;
import java.util.Set;

import static gym.integration.ProblemMatchers.problem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerIT
class TraineeControllerIT {

    private static final String USERNAME = "John_Smith";
    private static final String OTHER_USERNAME = "Mia_Wong";
    private static final String UNKNOWN_USERNAME = "Kate_Green";
    private static final Long UNKNOWN_ID = 999L;
    private static final String NEW_PASSWORD = "NewSecret12345!";
    private static final String WRONG_PASSWORD = "Wrong12345!";
    private static final String NEW_ADDRESS = "45 Elm Rd";
    private static final LocalDate NEW_BIRTH_DATE = LocalDate.of(1988, 11, 3);
    private static final LocalDateTime TRAINING_DATE = LocalDateTime.of(2030, 1, 10, 9, 0);

    private final ApiClient apiClient;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final UserRepository userRepository;

    private TraineeEntity trainee;
    private TraineeEntity otherTrainee;
    private TrainerEntity assignedTrainer;
    private TrainerEntity otherTrainer;

    TraineeControllerIT(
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
        assignedTrainer = trainerRepository.save(TestEntities.trainer("Anna", "Lee", TestEntities.crossfit()));
        otherTrainer = trainerRepository.save(TestEntities.trainer("Mark", "Brown", TestEntities.fitness()));
        var john = TestEntities.trainee("John", "Smith");
        john.getTrainers().add(assignedTrainer);
        trainee = traineeRepository.save(john);
        otherTrainee = traineeRepository.save(TestEntities.trainee("Mia", "Wong"));
    }

    @Test
    void create_nameAlreadyTaken_createsTraineeWithNextUsernameSuffix() throws Exception {
        var request = new CreateTrainee("John", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS);

        apiClient.send(HttpMethod.POST, "/trainees", request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("John_Smith_1"))
                .andExpect(jsonPath("$.address").value(NEW_ADDRESS));

        var created = traineeRepository.findByUsername("John_Smith_1").orElseThrow();
        assertEquals(NEW_BIRTH_DATE, created.getDateOfBirth());
        assertTrue(created.getUser().isActive());
    }

    @Test
    void create_invalidFirstName_returnsBadRequestAndCreatesNothing() throws Exception {
        var request = new CreateTrainee("J0hn", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS);

        apiClient.send(HttpMethod.POST, "/trainees", request)
                .andExpect(problem(HttpStatus.BAD_REQUEST, "validation-failed"))
                .andExpect(jsonPath("$.detail").value("First name must contain only letters."));

        assertEquals(2, traineeRepository.count());
    }

    @Test
    void getProfile_existingTrainee_returnsProfileWithTrainers() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainees?username=" + USERNAME)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(trainee.getId()))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.dateOfBirth").value(TestEntities.BIRTH_DATE.toString()))
                .andExpect(jsonPath("$.trainers.length()").value(1))
                .andExpect(jsonPath("$.trainers[0].username").value("Anna_Lee"));
    }

    @Test
    void getProfile_unknownUsername_returnsNotFound() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.GET, "/trainees?username=" + UNKNOWN_USERNAME)
                .andExpect(problem(HttpStatus.NOT_FOUND, "profile-not-found"));
    }

    @Test
    void update_ownProfile_savesChanges() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);

        apiClient.sendAs(token, HttpMethod.PUT, "/trainees/" + trainee.getId(), request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Johnny"))
                .andExpect(jsonPath("$.trainers.length()").value(1));

        var updated = traineeRepository.findByUsername(USERNAME).orElseThrow();
        assertEquals("Johnny", updated.getUser().getFirstName());
        assertEquals("Stone", updated.getUser().getLastName());
        assertEquals(NEW_BIRTH_DATE, updated.getDateOfBirth());
        assertEquals(NEW_ADDRESS, updated.getAddress());
    }

    @Test
    void update_profileOfOtherTrainee_returnsForbiddenAndUpdatesNothing() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);

        apiClient.sendAs(token, HttpMethod.PUT, "/trainees/" + otherTrainee.getId(), request)
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));

        var unchanged = traineeRepository.findByUsername(OTHER_USERNAME).orElseThrow();
        assertEquals("Mia", unchanged.getUser().getFirstName());
        assertEquals(TestEntities.ADDRESS, unchanged.getAddress());
    }

    @Test
    void delete_ownProfile_deletesTraineeUserAndTrainings() throws Exception {
        trainingRepository.save(TestEntities.training(trainee, assignedTrainer, "Morning WOD", TRAINING_DATE));
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.DELETE, "/trainees?username=" + USERNAME)
                .andExpect(status().isNoContent());

        assertTrue(traineeRepository.findByUsername(USERNAME).isEmpty());
        assertTrue(userRepository.findByUsername(USERNAME).isEmpty());
        assertEquals(0, trainingRepository.count());
    }

    @Test
    void delete_profileOfOtherTrainee_returnsForbiddenAndDeletesNothing() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.DELETE, "/trainees?username=" + OTHER_USERNAME)
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));

        assertTrue(traineeRepository.findByUsername(OTHER_USERNAME).isPresent());
    }

    @Test
    void changePassword_correctCurrentPassword_allowsLoginWithNewPassword() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainees/" + trainee.getId() + "/password", request)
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

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainees/" + trainee.getId() + "/password", request)
                .andExpect(problem(HttpStatus.BAD_REQUEST, "incorrect-current-password"));
    }

    @Test
    void updateAssignedTrainers_otherTrainer_replacesAssignedTrainer() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new UpdateAssignedTrainers(Set.of(otherTrainer.getId()));

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainees/" + trainee.getId() + "/trainers", request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainers.length()").value(1))
                .andExpect(jsonPath("$.trainers[0].id").value(otherTrainer.getId()));

        assertEquals(List.of(assignedTrainer), traineeRepository.findTrainersNotAssigned(USERNAME));
    }

    @Test
    void updateAssignedTrainers_unknownTrainer_returnsNotFoundAndUpdatesNothing() throws Exception {
        var token = apiClient.login(USERNAME);
        var request = new UpdateAssignedTrainers(Set.of(otherTrainer.getId(), UNKNOWN_ID));

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainees/" + trainee.getId() + "/trainers", request)
                .andExpect(problem(HttpStatus.NOT_FOUND, "profile-not-found"));

        assertEquals(List.of(otherTrainer), traineeRepository.findTrainersNotAssigned(USERNAME));
    }

    @Test
    void switchActive_activeTrainee_deactivatesAndRevokesToken() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainees/" + trainee.getId() + "/switch-active")
                .andExpect(status().isOk());

        assertFalse(userRepository.findByUsername(USERNAME).orElseThrow().isActive());
        apiClient.sendAs(token, HttpMethod.GET, "/trainees?username=" + USERNAME)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-required"));
    }

    @Test
    void switchActive_otherTrainee_returnsForbiddenAndKeepsActive() throws Exception {
        var token = apiClient.login(USERNAME);

        apiClient.sendAs(token, HttpMethod.PATCH, "/trainees/" + otherTrainee.getId() + "/switch-active")
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));

        assertTrue(userRepository.findByUsername(OTHER_USERNAME).orElseThrow().isActive());
    }

    @Test
    void getTrainings_trainerNameFilter_returnsMatchingTrainings() throws Exception {
        trainingRepository.save(TestEntities.training(trainee, assignedTrainer, "Morning WOD", TRAINING_DATE));
        trainingRepository.save(TestEntities.training(trainee, otherTrainer, "Cardio", TRAINING_DATE.plusDays(1)));
        var token = apiClient.login(USERNAME);
        var filter = new TraineeTrainingsFilter(USERNAME, null, null, "Anna", null);

        apiClient.sendAs(token, HttpMethod.POST, "/trainees/trainings", filter)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainings.length()").value(1))
                .andExpect(jsonPath("$.trainings[0].trainingName").value("Morning WOD"))
                .andExpect(jsonPath("$.trainings[0].trainer.username").value("Anna_Lee"));
    }

    @Test
    void getTrainings_callerIsTrainer_returnsForbidden() throws Exception {
        var token = apiClient.login("Anna_Lee");
        var filter = new TraineeTrainingsFilter(USERNAME, null, null, null, null);

        apiClient.sendAs(token, HttpMethod.POST, "/trainees/trainings", filter)
                .andExpect(problem(HttpStatus.FORBIDDEN, "access-denied"));
    }
}
