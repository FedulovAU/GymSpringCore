package gym.controller;

import gym.data.AuthenticationStateEntity;
import gym.data.TraineeEntity;
import gym.data.UserEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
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
import java.util.Set;

import static gym.controller.ControllerITPreconditionsUtil.NEW_ADDRESS;
import static gym.controller.ControllerITPreconditionsUtil.NEW_BIRTH_DATE;
import static gym.controller.ControllerITPreconditionsUtil.NEW_ID;
import static gym.controller.ControllerITPreconditionsUtil.NEW_PASSWORD;
import static gym.controller.ControllerITPreconditionsUtil.NEW_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TOKEN_VERSION;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_MIA_WONG_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_MIA_WONG_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_MIA_WONG_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_MARK_BROWN;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_MARK_BROWN_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_DATE;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_NAME;
import static gym.controller.ControllerITPreconditionsUtil.UNKNOWN_ID;
import static gym.controller.ControllerITPreconditionsUtil.UNKNOWN_USERNAME;
import static gym.controller.ControllerITPreconditionsUtil.WRONG_PASSWORD;
import static gym.controller.ControllerITPreconditionsUtil.authenticationState;
import static gym.controller.ControllerITPreconditionsUtil.traineeJohnSmithWithTrainerAnnaLee;
import static gym.controller.ControllerITPreconditionsUtil.traineeMiaWong;
import static gym.controller.ControllerITPreconditionsUtil.trainerAnnaLee;
import static gym.controller.ControllerITPreconditionsUtil.trainerMarkBrown;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class TraineeControllerIT {

    private final ApiClient apiClient;
    private final PasswordEncoder passwordEncoder;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final UserRepository userRepository;
    private final AuthenticationStateRepository authenticationStateRepository;

    private TraineeEntity trainee;
    private UserEntity user;

    TraineeControllerIT(
            ApiClient apiClient,
            PasswordEncoder passwordEncoder,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            UserRepository userRepository,
            AuthenticationStateRepository authenticationStateRepository) {
        this.apiClient = apiClient;
        this.passwordEncoder = passwordEncoder;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.userRepository = userRepository;
        this.authenticationStateRepository = authenticationStateRepository;
    }

    @BeforeEach
    void setUp() {
        trainee = traineeJohnSmithWithTrainerAnnaLee();
        user = trainee.getUser();
    }

    @Test
    void create_nameAlreadyTaken_createsTraineeWithNextUsernameSuffix() {
        when(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(TRAINEE_JOHN_SMITH_USERNAME))
                .thenReturn(Optional.of(user));
        when(traineeRepository.save(any())).thenAnswer(invocation -> {
            TraineeEntity saved = invocation.getArgument(0);
            saved.setId(NEW_ID);
            saved.getUser().setId(NEW_USER_ID);
            return saved;
        });

        var request = new CreateTrainee("John", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.send(HttpMethod.POST, "/trainees", request);

        var expected = new Trainee(
                NEW_ID, "John_Smith_1", "John", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS, List.of());
        assertThat(response).hasStatus(HttpStatus.CREATED).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc(TRAINEE_JOHN_SMITH_USERNAME);

        var expectedEntity = TestEntities.trainee("John", "Smith");
        expectedEntity.setId(NEW_ID);
        expectedEntity.getUser().setId(NEW_USER_ID);
        expectedEntity.setDateOfBirth(NEW_BIRTH_DATE);
        expectedEntity.setAddress(NEW_ADDRESS);
        expectedEntity.getUser().setUsername("John_Smith_1");
        expectedEntity.getUser().setUsernameSuffix(1);

        var captor = ArgumentCaptor.forClass(TraineeEntity.class);
        verify(traineeRepository).save(captor.capture());

        var saved = captor.getValue();
        expectedEntity.getUser().setPassword(saved.getUser().getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedEntity);

        var stateCaptor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(stateCaptor.capture());
        var expectedState = TestEntities.authenticationState(NEW_USER_ID, 0);
        assertThat(stateCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void create_invalidFirstName_returnsBadRequestAndCreatesNothing() {
        var request = new CreateTrainee("J0hn", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.send(HttpMethod.POST, "/trainees", request);

        var expected = TestProblems.validationFailed("First name must contain only letters.", "/trainees");
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verifyNoInteractions(userRepository, traineeRepository);
    }

    @Test
    void getProfile_existingTrainee_returnsProfileWithTrainers() {
        when(traineeRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(trainee));

        var response = apiClient.sendAs(user, HttpMethod.GET, "/trainees?username=" + TRAINEE_JOHN_SMITH_USERNAME);

        var expected = new Trainee(
                TRAINEE_JOHN_SMITH_ID,
                TRAINEE_JOHN_SMITH_USERNAME,
                "John",
                "Smith",
                TestEntities.BIRTH_DATE,
                TestEntities.ADDRESS,
                List.of(TRAINER_ANNA_LEE));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        verify(traineeRepository).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
    }

    @Test
    void getProfile_unknownUsername_returnsNotFound() {
        when(traineeRepository.findByUsername(UNKNOWN_USERNAME)).thenReturn(Optional.empty());

        var response = apiClient.sendAs(user, HttpMethod.GET, "/trainees?username=" + UNKNOWN_USERNAME);

        var expected = TestProblems.profileNotFound("Trainee not found.", "/trainees");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findByUsername(UNKNOWN_USERNAME);
    }

    @Test
    void update_ownProfile_savesChanges() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(traineeRepository.save(any())).then(returnsFirstArg());

        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainees/1", request);

        var expected = new Trainee(
                TRAINEE_JOHN_SMITH_ID,
                TRAINEE_JOHN_SMITH_USERNAME,
                "Johnny",
                "Stone",
                NEW_BIRTH_DATE,
                NEW_ADDRESS,
                List.of(TRAINER_ANNA_LEE));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(userRepository).findLockedById(TRAINEE_JOHN_SMITH_USER_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);

        var expectedEntity = traineeJohnSmithWithTrainerAnnaLee();
        expectedEntity.getUser().setFirstName("Johnny");
        expectedEntity.getUser().setLastName("Stone");
        expectedEntity.setDateOfBirth(NEW_BIRTH_DATE);
        expectedEntity.setAddress(NEW_ADDRESS);

        var captor = ArgumentCaptor.forClass(TraineeEntity.class);
        verify(traineeRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedEntity);
    }

    @Test
    void update_profileOfOtherTrainee_returnsForbiddenAndUpdatesNothing() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_MIA_WONG_ID))
                .thenReturn(Optional.of(() -> TRAINEE_MIA_WONG_USER_ID));

        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainees/2", request);

        var expected = TestProblems.notProfileOwner("/trainees/2");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_MIA_WONG_ID);
        verify(traineeRepository, never()).save(any());
    }

    @Test
    void update_unknownId_returnsNotFound() {
        when(traineeRepository.findUserIdByTraineeId(UNKNOWN_ID)).thenReturn(Optional.empty());

        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainees/999", request);

        var expected = TestProblems.profileNotFound("Trainee not found.", "/trainees/999");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(UNKNOWN_ID);
        verify(traineeRepository, never()).save(any());
    }

    @Test
    void delete_ownProfile_deletesTrainee() {
        when(traineeRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME)).thenReturn(Optional.of(trainee));

        var response = apiClient.sendAs(user, HttpMethod.DELETE, "/trainees?username=" + TRAINEE_JOHN_SMITH_USERNAME);

        assertThat(response).hasStatus(HttpStatus.NO_CONTENT).body().isEmpty();
        verify(traineeRepository, times(2)).findByUsername(TRAINEE_JOHN_SMITH_USERNAME);
        verify(userRepository).findLockedById(TRAINEE_JOHN_SMITH_USER_ID);
        verify(traineeRepository).delete(trainee);
        verify(authenticationStateRepository).deleteByUserId(TRAINEE_JOHN_SMITH_USER_ID);
    }

    @Test
    void delete_profileOfOtherTrainee_returnsForbiddenAndDeletesNothing() {
        when(traineeRepository.findByUsername(TRAINEE_MIA_WONG_USERNAME)).thenReturn(Optional.of(traineeMiaWong()));

        var response = apiClient.sendAs(user, HttpMethod.DELETE, "/trainees?username=" + TRAINEE_MIA_WONG_USERNAME);

        var expected = TestProblems.notProfileOwner("/trainees");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findByUsername(TRAINEE_MIA_WONG_USERNAME);
        verify(traineeRepository, never()).delete(any(TraineeEntity.class));
        verifyNoInteractions(authenticationStateRepository);
    }

    @Test
    void changePassword_correctCurrentPassword_savesNewPasswordAndRevokesTokens() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(authenticationState(TRAINEE_JOHN_SMITH_USER_ID)));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/password", request);

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(userRepository).findLockedById(TRAINEE_JOHN_SMITH_USER_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);

        var expectedUser = traineeJohnSmithWithTrainerAnnaLee().getUser();

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());

        var saved = captor.getValue();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, saved.getPassword())).isTrue();
        expectedUser.setPassword(saved.getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedUser);

        var stateCaptor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(stateCaptor.capture());
        var expectedState = TestEntities.authenticationState(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION + 1);
        assertThat(stateCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void changePassword_wrongCurrentPassword_returnsBadRequestAndKeepsPassword() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));

        var request = new ChangePassword(WRONG_PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/password", request);

        var expected = TestProblems.incorrectCurrentPassword("/trainees/1/password");
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(authenticationStateRepository);
    }

    @Test
    void changePassword_otherTrainee_returnsForbiddenAndKeepsPassword() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_MIA_WONG_ID))
                .thenReturn(Optional.of(() -> TRAINEE_MIA_WONG_USER_ID));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/2/password", request);

        var expected = TestProblems.notProfileOwner("/trainees/2/password");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_MIA_WONG_ID);
        verifyNoInteractions(userRepository, authenticationStateRepository);
    }

    @Test
    void updateAssignedTrainers_otherTrainer_replacesAssignedTrainer() {
        var trainerMarkBrown = trainerMarkBrown();
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findAllByIds(Set.of(TRAINER_MARK_BROWN_ID))).thenReturn(List.of(trainerMarkBrown));

        var request = new UpdateAssignedTrainers(Set.of(TRAINER_MARK_BROWN_ID));
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/trainers", request);

        var expected = new Trainee(
                TRAINEE_JOHN_SMITH_ID,
                TRAINEE_JOHN_SMITH_USERNAME,
                "John",
                "Smith",
                TestEntities.BIRTH_DATE,
                TestEntities.ADDRESS,
                List.of(TRAINER_MARK_BROWN));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        assertThat(trainee.getTrainers()).containsExactly(trainerMarkBrown);

        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(userRepository).findLockedById(TRAINEE_JOHN_SMITH_USER_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(trainerRepository).findAllByIds(Set.of(TRAINER_MARK_BROWN_ID));
    }

    @Test
    void updateAssignedTrainers_unknownTrainer_returnsNotFoundAndUpdatesNothing() {
        var trainerIds = Set.of(TRAINER_MARK_BROWN_ID, UNKNOWN_ID);
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findAllByIds(trainerIds)).thenReturn(List.of(trainerMarkBrown()));

        var request = new UpdateAssignedTrainers(trainerIds);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/trainers", request);

        var expected = TestProblems.profileNotFound("Trainer not found.", "/trainees/1/trainers");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        assertThat(trainee.getTrainers()).containsExactly(trainerAnnaLee());

        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(trainerRepository).findAllByIds(trainerIds);
    }

    @Test
    void updateAssignedTrainers_otherTrainee_returnsForbiddenAndUpdatesNothing() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_MIA_WONG_ID))
                .thenReturn(Optional.of(() -> TRAINEE_MIA_WONG_USER_ID));

        var request = new UpdateAssignedTrainers(Set.of(TRAINER_MARK_BROWN_ID));
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/2/trainers", request);

        var expected = TestProblems.notProfileOwner("/trainees/2/trainers");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_MIA_WONG_ID);
        verify(traineeRepository, never()).findById(any());
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void switchActive_activeTrainee_deactivatesAndRevokesTokens() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(authenticationStateRepository.findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID))
                .thenReturn(Optional.of(authenticationState(TRAINEE_JOHN_SMITH_USER_ID)));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/switch-active");

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(userRepository).findLockedById(TRAINEE_JOHN_SMITH_USER_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(authenticationStateRepository).findLockedByUserId(TRAINEE_JOHN_SMITH_USER_ID);

        var expectedUser = traineeJohnSmithWithTrainerAnnaLee().getUser();
        expectedUser.setActive(false);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedUser);

        var stateCaptor = ArgumentCaptor.forClass(AuthenticationStateEntity.class);
        verify(authenticationStateRepository).save(stateCaptor.capture());
        var expectedState = TestEntities.authenticationState(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION + 1);
        assertThat(stateCaptor.getValue()).usingRecursiveComparison().isEqualTo(expectedState);
    }

    @Test
    void switchActive_otherTrainee_returnsForbiddenAndKeepsActive() {
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_MIA_WONG_ID))
                .thenReturn(Optional.of(() -> TRAINEE_MIA_WONG_USER_ID));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/2/switch-active");

        var expected = TestProblems.notProfileOwner("/trainees/2/switch-active");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_MIA_WONG_ID);
        verifyNoInteractions(userRepository, authenticationStateRepository);
    }

    @Test
    void getTrainings_allFilters_returnsFoundTrainings() {
        var day = TRAINING_DATE.toLocalDate();
        var filter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, day, day, "Anna", TrainingType.CROSSFIT);
        var training = TestEntities.training(trainee, trainerAnnaLee(), TRAINING_NAME, TRAINING_DATE);
        training.setId(TRAINING_ID);

        when(trainingRepository.findTraineeTrainings(filter)).thenReturn(List.of(training));

        var response = apiClient.sendAs(user, HttpMethod.POST, "/trainees/trainings", filter);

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
        verify(trainingRepository).findTraineeTrainings(filter);
    }

    @Test
    void getTrainings_callerIsTrainer_returnsForbidden() {
        var filter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, null, null, null, null);
        var response = apiClient.sendAs(trainerAnnaLee().getUser(), HttpMethod.POST, "/trainees/trainings", filter);

        var expected = TestProblems.accessDenied("/trainees/trainings");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verifyNoInteractions(trainingRepository);
    }
}
