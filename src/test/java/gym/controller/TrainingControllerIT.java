package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.enums.TrainingType;
import gym.integration.ControllerIT;
import gym.integration.RestAssuredClient;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.util.List;
import java.util.Optional;

import static gym.controller.ControllerITPreconditionsUtil.ADD_TRAINING;
import static gym.controller.ControllerITPreconditionsUtil.TOKEN_VERSION;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINEE_JOHN_SMITH_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINER_ANNA_LEE_USER_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_DATE;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_ID;
import static gym.controller.ControllerITPreconditionsUtil.TRAINING_NAME;
import static gym.controller.ControllerITPreconditionsUtil.traineeJohnSmithWithTrainerAnnaLee;
import static gym.controller.ControllerITPreconditionsUtil.trainerAnnaLee;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class TrainingControllerIT {

    private final RestAssuredClient client;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;
    private final AuthenticationStateRepository authenticationStateRepository;

    private TraineeEntity trainee;
    private TrainerEntity trainer;

    TrainingControllerIT(
            RestAssuredClient client,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository,
            AuthenticationStateRepository authenticationStateRepository) {
        this.client = client;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
        this.authenticationStateRepository = authenticationStateRepository;
    }

    @BeforeEach
    void setUp() {
        trainer = trainerAnnaLee();
        trainee = traineeJohnSmithWithTrainerAnnaLee();
    }

    @Test
    void add_assignedTrainer_savesTraining() {
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ANNA_LEE_ID))
                .thenReturn(Optional.of(() -> TRAINER_ANNA_LEE_USER_ID));
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID))
                .thenReturn(Optional.of(() -> TRAINEE_JOHN_SMITH_USER_ID));
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of());
        when(trainingRepository.findAllByTrainee(trainee)).thenReturn(List.of());
        when(trainingRepository.save(any())).thenAnswer(invocation -> {
            TrainingEntity saved = invocation.getArgument(0);
            saved.setId(TRAINING_ID);
            return saved;
        });

        var actual = client.as(trainer.getUser(), TOKEN_VERSION)
                .body(ADD_TRAINING)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.OK.value())
                .extract().asString();

        assertThat(actual).isEmpty();

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION);
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ANNA_LEE_ID);
        verify(userRepository).findLockedById(TRAINER_ANNA_LEE_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_JOHN_SMITH_ID);
        verify(userRepository).findLockedById(TRAINEE_JOHN_SMITH_USER_ID);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verify(trainingRepository).findAllByTrainer(trainer);
        verify(trainingRepository).findAllByTrainee(trainee);

        var expectedEntity = TestEntities.training(trainee, trainer, TRAINING_NAME, TRAINING_DATE);
        expectedEntity.setId(TRAINING_ID);

        var captor = ArgumentCaptor.forClass(TrainingEntity.class);
        verify(trainingRepository).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(expectedEntity);
    }

    @Test
    void add_overlappingTraining_returnsConflictAndSavesNothing() {
        var existingDate = TRAINING_DATE.minusMinutes(30);
        var existing = TestEntities.training(trainee, trainer, "Existing WOD", existingDate);

        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of(existing));

        var actual = client.as(trainer.getUser(), TOKEN_VERSION)
                .body(ADD_TRAINING)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.CONFLICT.value())
                .extract().as(ProblemDetail.class);

        var detail = "Trainer already has a training at that time: 'Existing WOD' (%s - %s)."
                .formatted(existingDate, existingDate.plusMinutes(TestEntities.DURATION_MINUTES));

        var expected = TestProblems.trainingCannotBeScheduled(detail, "/trainings");
        assertThat(actual).isEqualTo(expected);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verify(trainingRepository).findAllByTrainer(trainer);
        verify(trainingRepository, never()).save(any());
    }

    @Test
    void add_notAssignedTrainer_returnsConflictAndSavesNothing() {
        trainee.getTrainers().clear();
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(traineeRepository.findById(TRAINEE_JOHN_SMITH_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findById(TRAINER_ANNA_LEE_ID)).thenReturn(Optional.of(trainer));

        var actual = client.as(trainer.getUser(), TOKEN_VERSION)
                .body(ADD_TRAINING)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.CONFLICT.value())
                .extract().as(ProblemDetail.class);

        var detail = "Trainer is not assigned to the trainee.";
        var expected = TestProblems.trainingCannotBeScheduled(detail, "/trainings");

        assertThat(actual).isEqualTo(expected);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION);
        verify(traineeRepository).findById(TRAINEE_JOHN_SMITH_ID);
        verify(trainerRepository).findById(TRAINER_ANNA_LEE_ID);
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void add_callerIsTrainee_returnsForbiddenAndSavesNothing() {
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        var actual = client.as(trainee.getUser(), TOKEN_VERSION)
                .body(ADD_TRAINING)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.FORBIDDEN.value())
                .extract().as(ProblemDetail.class);

        var expected = TestProblems.accessDenied("/trainings");
        assertThat(actual).isEqualTo(expected);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION);
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void getTrainingTypes_callerIsTrainee_returnsEveryType() {
        var types = List.of(TestEntities.bodyBuilding(), TestEntities.crossfit(), TestEntities.fitness());
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(trainingTypeRepository.findAll()).thenReturn(types);

        var actual = client.as(trainee.getUser(), TOKEN_VERSION)
                .when().get("/trainings/training-types")
                .then().statusCode(HttpStatus.OK.value())
                .extract().as(TrainingTypes.class);

        var expected = new TrainingTypes(List.of(
                new TrainingTypeReference(1, TrainingType.BODY_BUILDING),
                new TrainingTypeReference(2, TrainingType.CROSSFIT),
                new TrainingTypeReference(3, TrainingType.FITNESS)));
        assertThat(actual).isEqualTo(expected);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINEE_JOHN_SMITH_USER_ID, TOKEN_VERSION);
        verify(trainingTypeRepository).findAll();
    }

    @Test
    void getTrainingTypes_callerIsTrainer_returnsForbidden() {
        when(authenticationStateRepository.existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        var actual = client.as(trainer.getUser(), TOKEN_VERSION)
                .when().get("/trainings/training-types")
                .then().statusCode(HttpStatus.FORBIDDEN.value())
                .extract().as(ProblemDetail.class);

        var expected = TestProblems.accessDenied("/trainings/training-types");
        assertThat(actual).isEqualTo(expected);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(TRAINER_ANNA_LEE_USER_ID, TOKEN_VERSION);
        verifyNoInteractions(trainingTypeRepository);
    }
}
