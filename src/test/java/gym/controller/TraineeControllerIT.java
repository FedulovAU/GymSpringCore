package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.UserEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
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
import gym.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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

    private static final Long ID = 1L;
    private static final Long USER_ID = 10L;
    private static final Long OTHER_ID = 2L;
    private static final Long OTHER_USER_ID = 11L;
    private static final Long TRAINER_ID = 3L;
    private static final Long TRAINER_USER_ID = 12L;
    private static final Long OTHER_TRAINER_ID = 4L;
    private static final Long OTHER_TRAINER_USER_ID = 13L;
    private static final Long TRAINING_ID = 5L;
    private static final Long UNKNOWN_ID = 999L;
    private static final String USERNAME = "John_Smith";
    private static final String OTHER_USERNAME = "Mia_Wong";
    private static final String UNKNOWN_USERNAME = "Kate_Green";
    private static final String NEW_PASSWORD = "NewSecret12345!";
    private static final String WRONG_PASSWORD = "Wrong12345!";
    private static final String NEW_ADDRESS = "45 Elm Rd";
    private static final LocalDate NEW_BIRTH_DATE = LocalDate.of(1988, 11, 3);
    private static final LocalDateTime TRAINING_DATE = LocalDateTime.of(2030, 1, 10, 9, 0);
    private static final Trainer TRAINER =
            new Trainer(TRAINER_ID, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT, null);
    private static final Trainer OTHER_TRAINER =
            new Trainer(OTHER_TRAINER_ID, "Mark_Brown", "Mark", "Brown", TrainingType.FITNESS, null);

    private final ApiClient apiClient;
    private final PasswordEncoder passwordEncoder;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final UserRepository userRepository;

    private TraineeEntity trainee;
    private UserEntity user;

    TraineeControllerIT(
            ApiClient apiClient,
            PasswordEncoder passwordEncoder,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            UserRepository userRepository) {
        this.apiClient = apiClient;
        this.passwordEncoder = passwordEncoder;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        trainee = trainee();
        user = trainee.getUser();
    }

    @Test
    void create_nameAlreadyTaken_createsTraineeWithNextUsernameSuffix() {
        when(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(USERNAME)).thenReturn(Optional.of(user));
        when(traineeRepository.save(any())).thenAnswer(invocation -> {
            TraineeEntity saved = invocation.getArgument(0);
            saved.setId(OTHER_ID);
            return saved;
        });

        var request = new CreateTrainee("John", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.send(HttpMethod.POST, "/trainees", request);

        var expected = new Trainee(
                OTHER_ID, "John_Smith_1", "John", "Smith", NEW_BIRTH_DATE, NEW_ADDRESS, List.of());
        assertThat(response).hasStatus(HttpStatus.CREATED).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc(USERNAME);

        var expectedEntity = TestEntities.trainee("John", "Smith");
        expectedEntity.setId(OTHER_ID);
        expectedEntity.setDateOfBirth(NEW_BIRTH_DATE);
        expectedEntity.setAddress(NEW_ADDRESS);
        expectedEntity.getUser().setUsername("John_Smith_1");
        expectedEntity.getUser().setUsernameSuffix(1);

        var captor = ArgumentCaptor.forClass(TraineeEntity.class);
        verify(traineeRepository).save(captor.capture());

        var saved = captor.getValue();
        expectedEntity.getUser().setPassword(saved.getUser().getPassword());
        assertThat(saved).usingRecursiveComparison().isEqualTo(expectedEntity);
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
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));

        var response = apiClient.sendAs(user, HttpMethod.GET, "/trainees?username=" + USERNAME);

        var expected = new Trainee(
                ID, USERNAME, "John", "Smith", TestEntities.BIRTH_DATE, TestEntities.ADDRESS, List.of(TRAINER));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        verify(traineeRepository).findByUsername(USERNAME);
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
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        when(traineeRepository.save(any())).then(returnsFirstArg());

        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainees/1", request);

        var expected = new Trainee(ID, USERNAME, "Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS, List.of(TRAINER));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);

        var expectedEntity = trainee();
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
        when(traineeRepository.findUserIdByTraineeId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var request = new UpdateTrainee("Johnny", "Stone", NEW_BIRTH_DATE, NEW_ADDRESS);
        var response = apiClient.sendAs(user, HttpMethod.PUT, "/trainees/2", request);

        var expected = TestProblems.accessDenied("/trainees/2");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(OTHER_ID);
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
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));

        var response = apiClient.sendAs(user, HttpMethod.DELETE, "/trainees?username=" + USERNAME);

        assertThat(response).hasStatus(HttpStatus.NO_CONTENT).body().isEmpty();
        verify(traineeRepository, times(2)).findByUsername(USERNAME);
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).delete(trainee);
    }

    @Test
    void delete_profileOfOtherTrainee_returnsForbiddenAndDeletesNothing() {
        when(traineeRepository.findByUsername(OTHER_USERNAME)).thenReturn(Optional.of(otherTrainee()));

        var response = apiClient.sendAs(user, HttpMethod.DELETE, "/trainees?username=" + OTHER_USERNAME);

        var expected = TestProblems.accessDenied("/trainees");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findByUsername(OTHER_USERNAME);
        verify(traineeRepository, never()).delete(any(TraineeEntity.class));
    }

    @Test
    void changePassword_correctCurrentPassword_savesNewPasswordAndRevokesTokens() {
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/password", request);

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(traineeRepository).findUserIdByTraineeId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);

        var expectedUser = trainee().getUser();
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
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));

        var request = new ChangePassword(WRONG_PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/password", request);

        var expected = TestProblems.incorrectCurrentPassword("/trainees/1/password");
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(traineeRepository).findUserIdByTraineeId(ID);
        verify(traineeRepository).findById(ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_otherTrainee_returnsForbiddenAndKeepsPassword() {
        when(traineeRepository.findUserIdByTraineeId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var request = new ChangePassword(TestEntities.PASSWORD, NEW_PASSWORD);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/2/password", request);

        var expected = TestProblems.accessDenied("/trainees/2/password");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(OTHER_ID);
        verifyNoInteractions(userRepository);
    }

    @Test
    void updateAssignedTrainers_otherTrainer_replacesAssignedTrainer() {
        var otherTrainer = otherTrainer();
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findAllByIds(Set.of(OTHER_TRAINER_ID))).thenReturn(List.of(otherTrainer));

        var request = new UpdateAssignedTrainers(Set.of(OTHER_TRAINER_ID));
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/trainers", request);

        var expected = new Trainee(
                ID, USERNAME, "John", "Smith", TestEntities.BIRTH_DATE, TestEntities.ADDRESS, List.of(OTHER_TRAINER));
        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainee.class).isEqualTo(expected);
        assertThat(trainee.getTrainers()).containsExactly(otherTrainer);

        verify(traineeRepository).findUserIdByTraineeId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);
        verify(trainerRepository).findAllByIds(Set.of(OTHER_TRAINER_ID));
    }

    @Test
    void updateAssignedTrainers_unknownTrainer_returnsNotFoundAndUpdatesNothing() {
        var trainerIds = Set.of(OTHER_TRAINER_ID, UNKNOWN_ID);
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findAllByIds(trainerIds)).thenReturn(List.of(otherTrainer()));

        var request = new UpdateAssignedTrainers(trainerIds);
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/trainers", request);

        var expected = TestProblems.profileNotFound("Trainer not found.", "/trainees/1/trainers");
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        assertThat(trainee.getTrainers()).containsExactly(trainer());

        verify(traineeRepository).findUserIdByTraineeId(ID);
        verify(traineeRepository).findById(ID);
        verify(trainerRepository).findAllByIds(trainerIds);
    }

    @Test
    void updateAssignedTrainers_otherTrainee_returnsForbiddenAndUpdatesNothing() {
        when(traineeRepository.findUserIdByTraineeId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var request = new UpdateAssignedTrainers(Set.of(OTHER_TRAINER_ID));
        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/2/trainers", request);

        var expected = TestProblems.accessDenied("/trainees/2/trainers");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);

        verify(traineeRepository).findUserIdByTraineeId(OTHER_ID);
        verify(traineeRepository, never()).findById(any());
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void switchActive_activeTrainee_deactivatesAndRevokesTokens() {
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(() -> USER_ID));
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/1/switch-active");

        assertThat(response).hasStatus(HttpStatus.OK).body().isEmpty();
        verify(traineeRepository).findUserIdByTraineeId(ID);
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);

        var expectedUser = trainee().getUser();
        expectedUser.setActive(false);
        expectedUser.getAuthenticationState().setTokenVersion(1);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedUser);
    }

    @Test
    void switchActive_otherTrainee_returnsForbiddenAndKeepsActive() {
        when(traineeRepository.findUserIdByTraineeId(OTHER_ID)).thenReturn(Optional.of(() -> OTHER_USER_ID));

        var response = apiClient.sendAs(user, HttpMethod.PATCH, "/trainees/2/switch-active");

        var expected = TestProblems.accessDenied("/trainees/2/switch-active");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verify(traineeRepository).findUserIdByTraineeId(OTHER_ID);
        verifyNoInteractions(userRepository);
    }

    @Test
    void getTrainings_allFilters_returnsFoundTrainings() {
        var day = TRAINING_DATE.toLocalDate();
        var filter = new TraineeTrainingsFilter(USERNAME, day, day, "Anna", TrainingType.CROSSFIT);
        var training = TestEntities.training(trainee, trainer(), "Morning WOD", TRAINING_DATE);
        training.setId(TRAINING_ID);

        when(trainingRepository.findTraineeTrainings(filter)).thenReturn(List.of(training));

        var response = apiClient.sendAs(user, HttpMethod.POST, "/trainees/trainings", filter);

        var expectedTrainee = new Trainee(
                ID, USERNAME, "John", "Smith", TestEntities.BIRTH_DATE, TestEntities.ADDRESS, null);
        var expectedTraining = new Training(
                TRAINING_ID,
                expectedTrainee,
                TRAINER,
                "Morning WOD",
                TrainingType.CROSSFIT,
                TRAINING_DATE,
                TestEntities.DURATION_MINUTES);
        var expected = new Trainings(List.of(expectedTraining));

        assertThat(response).hasStatus(HttpStatus.OK).bodyJson().convertTo(Trainings.class).isEqualTo(expected);
        verify(trainingRepository).findTraineeTrainings(filter);
    }

    @Test
    void getTrainings_callerIsTrainer_returnsForbidden() {
        var filter = new TraineeTrainingsFilter(USERNAME, null, null, null, null);
        var response = apiClient.sendAs(trainer().getUser(), HttpMethod.POST, "/trainees/trainings", filter);

        var expected = TestProblems.accessDenied("/trainees/trainings");
        assertThat(response)
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .convertTo(ProblemDetail.class)
                .isEqualTo(expected);
        verifyNoInteractions(trainingRepository);
    }

    private static TraineeEntity trainee() {
        var trainee = TestEntities.traineeWithId(ID, USER_ID, "John", "Smith");
        trainee.getTrainers().add(trainer());
        return trainee;
    }

    private static TraineeEntity otherTrainee() {
        return TestEntities.traineeWithId(OTHER_ID, OTHER_USER_ID, "Mia", "Wong");
    }

    private static TrainerEntity trainer() {
        var specialization = TestEntities.crossfit();
        return TestEntities.trainerWithId(TRAINER_ID, TRAINER_USER_ID, "Anna", "Lee", specialization);
    }

    private static TrainerEntity otherTrainer() {
        var specialization = TestEntities.fitness();
        return TestEntities.trainerWithId(OTHER_TRAINER_ID, OTHER_TRAINER_USER_ID, "Mark", "Brown", specialization);
    }
}
