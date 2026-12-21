package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.UserEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.Training;
import gym.dto.response.Trainings;
import gym.enums.TrainingType;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestEntities;
import gym.integration.TestProblems;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingRepository;
import gym.repository.TrainingTypeRepository;
import gym.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class TrainerControllerIT {

    private static final Long ID = 1L;
    private static final Long USER_ID = 10L;
    private static final Long OTHER_ID = 2L;
    private static final Long OTHER_USER_ID = 11L;
    private static final Long TRAINEE_ID = 3L;
    private static final Long TRAINEE_USER_ID = 12L;
    private static final Long TRAINING_ID = 5L;
    private static final Long UNKNOWN_ID = 999L;
    private static final String USERNAME = "Anna_Lee";
    private static final String TRAINEE_USERNAME = "John_Smith";
    private static final String UNKNOWN_USERNAME = "Kate_Green";
    private static final String NEW_PASSWORD = "NewSecret12345!";
    private static final String WRONG_PASSWORD = "Wrong12345!";
    private static final LocalDateTime TRAINING_DATE = LocalDateTime.of(2030, 1, 10, 9, 0);
    private static final Trainee TRAINEE = new Trainee(
            TRAINEE_ID, TRAINEE_USERNAME, "John", "Smith", TestEntities.BIRTH_DATE, TestEntities.ADDRESS, null);

    private final ApiClient apiClient;
    private final PasswordEncoder passwordEncoder;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;

    private TrainerEntity trainer;
    private UserEntity user;

    TrainerControllerIT(
            ApiClient apiClient,
            PasswordEncoder passwordEncoder,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository) {
        this.apiClient = apiClient;
        this.passwordEncoder = passwordEncoder;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        trainer = trainer();
        user = trainer.getUser();
    }

    @Test
    void create_validRequest_createsTrainer() {
        var fitness = Optional.of(TestEntities.fitness());
        when(trainingTypeRepository.findByTrainingType(TrainingType.FITNESS)).thenReturn(fitness);
        when(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc("Sara_Connor"))
                .thenReturn(Optional.empty());
        when(trainerRepository.save(any())).thenAnswer(invocation -> {
            TrainerEntity saved = invocation.getArgument(0);
            saved.setId(OTHER_ID);
            return saved;
        });

        var request = new CreateTrainer("Sara", "Connor", TrainingType.FITNESS);
        var response = apiClient.send(HttpMethod.POST, "/trainers", request);

        var expected = new Trainer(OTHER_ID, "Sara_Connor", "Sara", "Connor", TrainingType.FITNESS, List.of());
        assertThat(response).hasStatus(HttpStatus.CREATED).bodyJson().convertTo(Trainer.class).isEqualTo(expected);
        verify(trainingTypeRepository).findByTrainingType(TrainingType.FITNESS);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc("Sara_Connor");

        var expectedEntity = TestEntities.trainer("Sara", "Connor", TestEntities.fitness());
        expectedEntity.setId(OTHER_ID);

        var captor = ArgumentCaptor.forClass(TrainerEntity.class);
        verify(trainerRepository).save(captor.capture());

        var saved = captor.getValue();
        expectedEntity.getUser().setPassword(saved.getUser().getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedEntity);
    }

    @Test
    void create_missingSpecialization_returnsBadRequestAndCreatesNothing() {
        var request = new CreateTrainer("Sara", "Connor", null);
        var response = apiClient.send(HttpMethod.POST, "/trainers", request);

        var expected = TestProblems.validationFailed("Specialization is required.", "/trainers");
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verifyNoInteractions(trainingTypeRepository, userRepository, trainerRepository);
    }

    @Test
    void getProfile_existingTrainer_returnsProfileWithTrainees() {
        when(trainerRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainer));

        var response = apiClient.sendAs(user, HttpMethod.GET, "/trainers?username=" + USERNAME);

        var expected = new Trainer(ID, USERNAME, "Anna", "Lee", TrainingType.CROSSFIT, List.of(TRAINEE));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainer.class).isEqualTo(expected);
        verify(trainerRepository).findByUsername(USERNAME);
    }

    @Test
    void getProfile_unknownUsername_returnsNotFound() {
        when(trainerRepository.findByUsername(UNKNOWN_USERNAME)).thenReturn(Optional.empty());

        var response = apiClient.sendAs(user, HttpMethod.GET, "/trainers?username=" + UNKNOWN_USERNAME);

        var expected = TestProblems.profileNotFound("Trainer not found.", "/trainers");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(trainerRepository).findByUsername(UNKNOWN_USERNAME);
    }

    @Test
    void update_ownProfile_savesChanges() {
        var bodyBuilding = Optional.of(TestEntities.bodyBuilding());
        when(trainerRepository.findUserIdByTrainerId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));
        when(trainingTypeRepository.findByTrainingType(TrainingType.BODY_BUILDING)).thenReturn(bodyBuilding);
        when(trainerRepository.save(any())).then(returnsFirstArg());

        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainers/1", request);

        var expected = new Trainer(ID, USERNAME, "Annie", "Stone", TrainingType.BODY_BUILDING, List.of(TRAINEE));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainer.class).isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(trainerRepository).findById(ID);
        verify(trainingTypeRepository).findByTrainingType(TrainingType.BODY_BUILDING);

        var expectedEntity = trainer();
        expectedEntity.getUser().setFirstName("Annie");
        expectedEntity.getUser().setLastName("Stone");
        expectedEntity.setSpecialization(TestEntities.bodyBuilding());

        var captor = ArgumentCaptor.forClass(TrainerEntity.class);
        verify(trainerRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedEntity);
    }

    @Test
    void update_profileOfOtherTrainer_returnsForbiddenAndUpdatesNothing() {
        when(trainerRepository.findUserIdByTrainerId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainers/2", request);

        var expected = TestProblems.accessDenied("/trainers/2");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(OTHER_ID);
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void update_unknownId_returnsNotFound() {
        when(trainerRepository.findUserIdByTrainerId(UNKNOWN_ID)).thenReturn(Optional.empty());

        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainers/999", request);

        var expected = TestProblems.profileNotFound("Trainer not found.", "/trainers/999");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(UNKNOWN_ID);
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void changePassword_correctCurrentPassword_savesNewPasswordAndRevokesTokens() {
        when(trainerRepository.findUserIdByTrainerId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/1/password", request);

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(trainerRepository).findUserIdByTrainerId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(trainerRepository).findById(ID);

        var expectedUser = trainer().getUser();
        expectedUser.getAuthenticationState().setTokenVersion(1);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());

        var saved = captor.getValue();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, saved.getPassword())).isTrue();
        expectedUser.setPassword(saved.getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedUser);
    }

    @Test
    void changePassword_wrongCurrentPassword_returnsBadRequestAndKeepsPassword() {
        when(trainerRepository.findUserIdByTrainerId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));

        var request = new ChangePassword(WRONG_PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/1/password", request);

        var expected = TestProblems.incorrectCurrentPassword("/trainers/1/password");
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(ID);
        verify(trainerRepository).findById(ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_otherTrainer_returnsForbiddenAndKeepsPassword() {
        when(trainerRepository.findUserIdByTrainerId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/2/password", request);

        var expected = TestProblems.accessDenied("/trainers/2/password");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(trainerRepository).findUserIdByTrainerId(OTHER_ID);
        verifyNoInteractions(userRepository);
    }

    @Test
    void switchActive_activeTrainer_deactivatesAndRevokesTokens() {
        when(trainerRepository.findUserIdByTrainerId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/1/switch-active");

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(trainerRepository).findUserIdByTrainerId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(trainerRepository).findById(ID);

        var expectedUser = trainer().getUser();
        expectedUser.setActive(false);
        expectedUser.getAuthenticationState().setTokenVersion(1);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedUser);
    }

    @Test
    void switchActive_otherTrainer_returnsForbiddenAndKeepsActive() {
        when(trainerRepository.findUserIdByTrainerId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/2/switch-active");

        var expected = TestProblems.accessDenied("/trainers/2/switch-active");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(trainerRepository).findUserIdByTrainerId(OTHER_ID);
        verifyNoInteractions(userRepository);
    }

    @Test
    void getNotAssignedToTrainee_existingTrainee_returnsFoundTrainers() {
        when(traineeRepository.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee()));
        when(traineeRepository.findTrainersNotAssigned(TRAINEE_USERNAME)).thenReturn(List.of(otherTrainer()));

        var uri = "/trainers/not-assigned?traineeUsername=" + TRAINEE_USERNAME;
        var response = apiClient.sendAs(user, HttpMethod.GET, uri);

        var expectedTrainer = new Trainer(OTHER_ID, "Mark_Brown", "Mark", "Brown", TrainingType.FITNESS, null);
        var expected = new Trainers(List.of(expectedTrainer));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainers.class).isEqualTo(expected);
        verify(traineeRepository).findByUsername(TRAINEE_USERNAME);
        verify(traineeRepository).findTrainersNotAssigned(TRAINEE_USERNAME);
    }

    @Test
    void getNotAssignedToTrainee_unknownTrainee_returnsNotFound() {
        when(traineeRepository.findByUsername(UNKNOWN_USERNAME)).thenReturn(Optional.empty());

        var uri = "/trainers/not-assigned?traineeUsername=" + UNKNOWN_USERNAME;
        var response = apiClient.sendAs(user, HttpMethod.GET, uri);

        var expected = TestProblems.profileNotFound("Trainee not found.", "/trainers/not-assigned");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findByUsername(UNKNOWN_USERNAME);
        verify(traineeRepository, never()).findTrainersNotAssigned(any());
    }

    @Test
    void getTrainings_allFilters_returnsFoundTrainings() {
        var day = TRAINING_DATE.toLocalDate();
        var filter = new TrainerTrainingsFilter(USERNAME, day, day, "John");
        var training = TestEntities.training(trainee(), trainer, "Morning WOD", TRAINING_DATE);
        training.setId(TRAINING_ID);
        when(trainingRepository.findTrainerTrainings(filter)).thenReturn(List.of(training));

        var response = apiClient.sendAs(user, HttpMethod.POST, "/trainers/trainings", filter);

        var expectedTraining = new Training(
                TRAINING_ID,
                TRAINEE,
                new Trainer(ID, USERNAME, "Anna", "Lee", TrainingType.CROSSFIT, null),
                "Morning WOD",
                TrainingType.CROSSFIT,
                TRAINING_DATE,
                TestEntities.DURATION_MINUTES);
        var expected = new Trainings(List.of(expectedTraining));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainings.class).isEqualTo(expected);
        verify(trainingRepository).findTrainerTrainings(filter);
    }

    @Test
    void getTrainings_callerIsTrainee_returnsForbidden() {
        var filter = new TrainerTrainingsFilter(USERNAME, null, null, null);

        var response = apiClient.sendAs(trainee().getUser(), HttpMethod.POST, "/trainers/trainings", filter);

        var expected = TestProblems.accessDenied("/trainers/trainings");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verifyNoInteractions(trainingRepository);
    }

    private static TrainerEntity trainer() {
        var trainer = TestEntities.trainerWithId(ID, USER_ID, "Anna", "Lee", TestEntities.crossfit());
        trainer.getTrainees().add(trainee());
        return trainer;
    }

    private static TrainerEntity otherTrainer() {
        return TestEntities.trainerWithId(OTHER_ID, OTHER_USER_ID, "Mark", "Brown", TestEntities.fitness());
    }

    private static TraineeEntity trainee() {
        return TestEntities.traineeWithId(TRAINEE_ID, TRAINEE_USER_ID, "John", "Smith");
    }
}
