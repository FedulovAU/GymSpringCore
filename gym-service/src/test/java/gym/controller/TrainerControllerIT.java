package gym.controller;

import gym.data.AuthenticationStateEntity;
import gym.data.TrainerEntity;
import gym.data.UserEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.Training;
import gym.dto.response.Trainings;
import gym.enums.TrainingType;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestEntities;
import gym.integration.TestProblems;
import gym.repository.AuthenticationStateRepository;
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

import java.util.List;
import java.util.Optional;

import static gym.controller.ControllerITPreconditionsUtil.NEW_ID;
import static gym.controller.ControllerITPreconditionsUtil.NEW_PASSWORD;
import static gym.controller.ControllerITPreconditionsUtil.NEW_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TOKEN_VERSION;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_MARK_BROWN;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_MARK_BROWN_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_MARK_BROWN_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_DATE;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_NAME;
import static gym.controller.ControllerITPreconditionsUtil.UNKNOWN_ID;
import static gym.controller.ControllerITPreconditionsUtil.UNKNOWN_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.WRONG_PASSWORD;
import static gym.controller.ControllerITPreconditionsUtil.authenticationState;
import static gym.controller.ControllerITPreconditionsUtil.traineeJohnSmith;
import static gym.controller.ControllerITPreconditionsUtil.trainerAnnaLeeWithTraineeJohnSmith;
import static gym.controller.ControllerITPreconditionsUtil.trainerMarkBrown;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class TrainerControllerIT {

    private final ApiClient apiClient;
    private final PasswordEncoder passwordEncoder;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;
    private final AuthenticationStateRepository authenticationStateRepository;

    private TrainerEntity trainer;
    private UserEntity user;

    TrainerControllerIT(
            ApiClient apiClient,
            PasswordEncoder passwordEncoder,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository,
            AuthenticationStateRepository authenticationStateRepository) {
        this.apiClient = apiClient;
        this.passwordEncoder = passwordEncoder;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
        this.authenticationStateRepository = authenticationStateRepository;
    }

    @BeforeEach
    void setUp() {
        trainer = trainerAnnaLeeWithTraineeJohnSmith();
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
            saved.setId(NEW_ID);
            saved.getUser().setId(NEW_USER_ID);
            return saved;
        });

        var request = new CreateTrainer("Sara", "Connor", TrainingType.FITNESS);
        var response = apiClient.send(HttpMethod.POST, "/trainers", request);

        var expected = new Trainer(NEW_ID, "Sara_Connor", "Sara", "Connor", TrainingType.FITNESS, List.of());
        assertThat(response).hasStatus(HttpStatus.CREATED).bodyJson().convertTo(Trainer.class).isEqualTo(expected);
        verify(trainingTypeRepository).findByTrainingType(TrainingType.FITNESS);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc("Sara_Connor");

        var expectedEntity = TestEntities.trainer("Sara", "Connor", TestEntities.fitness());
        expectedEntity.setId(NEW_ID);
        expectedEntity.getUser().setId(NEW_USER_ID);

        var captor = ArgumentCaptor.forClass(TrainerEntity.class);
        verify(trainerRepository).save(captor.capture());

        var saved = captor.getValue();
        expectedEntity.getUser().setPassword(saved.getUser().getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedEntity);

        var stateCaptor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(stateCaptor.capture());
        var expectedState = TestEntities.authenticationState(NEW_USER_ID, 0);
        assertThat(stateCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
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
        when(trainerRepository.findByUsername(TRAINER_ANNA_LEE_USERNAME)).thenReturn(Optional.of(trainer));

        var response = apiClient.sendAs(user, HttpMethod.GET, "/trainers?username=" + TRAINER_ANNA_LEE_USERNAME);

        var expected = new Trainer(
                TRAINER_ANNA_LEE_ID,
                TRAINER_ANNA_LEE_USERNAME,
                "Anna",
                "Lee",
                TrainingType.CROSSFIT,
                List.of(TRAINEE_JOHN_SMITH));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainer.class).isEqualTo(expected);
        verify(trainerRepository).findByUsername(TRAINER_ANNA_LEE_USERNAME);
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
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ANNA_LEE_ID))
                .thenReturn(Optional.of(() -> TRAINER_ANNA_LEE_USER_ID));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));
        when(trainingTypeRepository.findByTrainingType(TrainingType.BODY_BUILDING)).thenReturn(bodyBuilding);
        when(trainerRepository.save(any())).then(returnsFirstArg());

        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainers/3", request);

        var expected = new Trainer(
                TRAINER_ANNA_LEE_ID,
                TRAINER_ANNA_LEE_USERNAME,
                "Annie",
                "Stone",
                TrainingType.BODY_BUILDING,
                List.of(TRAINEE_JOHN_SMITH));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainer.class).isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ANNA_LEE_ID);
        verify(userRepository).findLockedById(TRAINER_ANNA_LEE_USER_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verify(trainingTypeRepository).findByTrainingType(TrainingType.BODY_BUILDING);

        var expectedEntity = trainerAnnaLeeWithTraineeJohnSmith();
        expectedEntity.getUser().setFirstName("Annie");
        expectedEntity.getUser().setLastName("Stone");
        expectedEntity.setSpecialization(TestEntities.bodyBuilding());

        var captor = ArgumentCaptor.forClass(TrainerEntity.class);
        verify(trainerRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedEntity);
    }

    @Test
    void update_profileOfOtherTrainer_returnsForbiddenAndUpdatesNothing() {
        when(trainerRepository.findUserIdByTrainerId(TRAINER_MARK_BROWN_ID))
                .thenReturn(Optional.of(() -> TRAINER_MARK_BROWN_USER_ID));

        var request = new UpdateTrainer("Annie", "Stone", TrainingType.BODY_BUILDING);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainers/4", request);

        var expected = TestProblems.notProfileOwner("/trainers/4");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(TRAINER_MARK_BROWN_ID);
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
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ANNA_LEE_ID))
                .thenReturn(Optional.of(() -> TRAINER_ANNA_LEE_USER_ID));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));
        when(authenticationStateRepository.findLockedByUserId(TRAINER_ANNA_LEE_USER_ID))
                .thenReturn(Optional.of(authenticationState(TRAINER_ANNA_LEE_USER_ID)));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/3/password", request);

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ANNA_LEE_ID);
        verify(userRepository).findLockedById(TRAINER_ANNA_LEE_USER_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINER_ANNA_LEE_USER_ID);

        var expectedUser = trainerAnnaLeeWithTraineeJohnSmith().getUser();

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());

        var saved = captor.getValue();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, saved.getPassword())).isTrue();
        expectedUser.setPassword(saved.getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedUser);

        var stateCaptor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(stateCaptor.capture());
        var expectedState = TestEntities.authenticationState(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION + 1);
        assertThat(stateCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void changePassword_wrongCurrentPassword_returnsBadRequestAndKeepsPassword() {
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ANNA_LEE_ID))
                .thenReturn(Optional.of(() -> TRAINER_ANNA_LEE_USER_ID));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));

        var request = new ChangePassword(WRONG_PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/3/password", request);

        var expected = TestProblems.incorrectCurrentPassword("/trainers/3/password");
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ANNA_LEE_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(authenticationStateRepository);
    }

    @Test
    void changePassword_otherTrainer_returnsForbiddenAndKeepsPassword() {
        when(trainerRepository.findUserIdByTrainerId(TRAINER_MARK_BROWN_ID))
                .thenReturn(Optional.of(() -> TRAINER_MARK_BROWN_USER_ID));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/4/password", request);

        var expected = TestProblems.notProfileOwner("/trainers/4/password");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_MARK_BROWN_ID);
        verifyNoInteractions(userRepository, authenticationStateRepository);
    }

    @Test
    void switchActive_activeTrainer_deactivatesAndRevokesTokens() {
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ANNA_LEE_ID))
                .thenReturn(Optional.of(() -> TRAINER_ANNA_LEE_USER_ID));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));
        when(authenticationStateRepository.findLockedByUserId(TRAINER_ANNA_LEE_USER_ID))
                .thenReturn(Optional.of(authenticationState(TRAINER_ANNA_LEE_USER_ID)));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/3/switch-active");

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ANNA_LEE_ID);
        verify(userRepository).findLockedById(TRAINER_ANNA_LEE_USER_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINER_ANNA_LEE_USER_ID);

        var expectedUser = trainerAnnaLeeWithTraineeJohnSmith().getUser();
        expectedUser.setActive(false);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedUser);

        var stateCaptor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(stateCaptor.capture());
        var expectedState = TestEntities.authenticationState(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION + 1);
        assertThat(stateCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void switchActive_otherTrainer_returnsForbiddenAndKeepsActive() {
        when(trainerRepository.findUserIdByTrainerId(TRAINER_MARK_BROWN_ID))
                .thenReturn(Optional.of(() -> TRAINER_MARK_BROWN_USER_ID));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainers/4/switch-active");

        var expected = TestProblems.notProfileOwner("/trainers/4/switch-active");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_MARK_BROWN_ID);
        verifyNoInteractions(userRepository, authenticationStateRepository);
    }

    @Test
    void getNotAssignedToTrainee_existingTrainee_returnsFoundTrainers() {
        when(traineeRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(traineeJohnSmith()));
        when(traineeRepository.findTrainersNotAssigned(TRAINEE_JOHN_SMITH_USERNAME))
                .thenReturn(List.of(trainerMarkBrown()));

        var uri = "/trainers/not-assigned?traineeUsername=" + TRAINEE_JOHN_SMITH_USERNAME;
        var response = apiClient.sendAs(user, HttpMethod.GET, uri);

        var expected = new Trainers(List.of(TRAINER_MARK_BROWN));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainers.class).isEqualTo(expected);
        verify(traineeRepository).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(traineeRepository).findTrainersNotAssigned(TRAINEE_JOHN_SMITH_USERNAME);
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
        var filter = new TrainerTrainingsFilter(TRAINER_ANNA_LEE_USERNAME, day, day, "John");
        var training = TestEntities.training(traineeJohnSmith(), trainer, TRAINING_NAME, TRAINING_DATE);
        training.setId(TRAINING_ID);
        when(trainingRepository.findTrainerTrainings(filter)).thenReturn(List.of(training));

        var response = apiClient.sendAs(user, HttpMethod.POST, "/trainers/trainings", filter);

        var expectedTraining = new Training(
                TRAINING_ID,
                TRAINEE_JOHN_SMITH,
                TRAINER_ANNA_LEE,
                TRAINING_NAME,
                TrainingType.CROSSFIT,
                TRAINING_DATE,
                TestEntities.DURATION_MINUTES);
        var expected = new Trainings(List.of(expectedTraining));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainings.class).isEqualTo(expected);
        verify(trainingRepository).findTrainerTrainings(filter);
    }

    @Test
    void getTrainings_callerIsTrainee_returnsForbidden() {
        var filter = new TrainerTrainingsFilter(TRAINER_ANNA_LEE_USERNAME, null, null, null);

        var response = apiClient.sendAs(traineeJohnSmith().getUser(), HttpMethod.POST, "/trainers/trainings", filter);

        var expected = TestProblems.accessDenied("/trainers/trainings");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verifyNoInteractions(trainingRepository);
    }
}
