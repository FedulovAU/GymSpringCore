package gym.controller;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.request.AddTraining;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.enums.TrainingType;
import gym.integration.ControllerIT;
import gym.integration.RestAssuredClient;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ControllerIT
class TrainingControllerIT {

    private static final Long TRAINEE_ID = 1L;
    private static final Long TRAINEE_USER_ID = 10L;
    private static final Long TRAINER_ID = 2L;
    private static final Long TRAINER_USER_ID = 11L;
    private static final int TOKEN_VERSION = 0;
    private static final Long TRAINING_ID = 5L;
    private static final String TRAINING_NAME = "Morning WOD";
    private static final LocalDateTime TRAINING_DATE = LocalDate.now().plusDays(7).atTime(9, 0);
    private static final AddTraining REQUEST = new AddTraining(
            TRAINEE_ID, TRAINER_ID, TRAINING_NAME, TRAINING_DATE, TestEntities.DURATION_MINUTES);

    private final RestAssuredClient client;
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;

    private TraineeEntity trainee;
    private TrainerEntity trainer;

    TrainingControllerIT(
            RestAssuredClient client,
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            TrainingRepository trainingRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository) {
        this.client = client;
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.trainingRepository = trainingRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        trainer = TestEntities.trainerWithId(TRAINER_ID, TRAINER_USER_ID, "Anna", "Lee", TestEntities.crossfit());
        trainee = TestEntities.traineeWithId(TRAINEE_ID, TRAINEE_USER_ID, "John", "Smith");
        trainee.getTrainers().add(trainer);
    }

    @Test
    void add_assignedTrainer_savesTraining() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ID)).thenReturn(Optional.of(() -> TRAINER_USER_ID));
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_ID)).thenReturn(Optional.of(() -> TRAINEE_USER_ID));
        when(traineeRepository.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of());
        when(trainingRepository.findAllByTrainee(trainee)).thenReturn(List.of());
        when(trainingRepository.save(any())).thenAnswer(invocation -> {
            TrainingEntity saved = invocation.getArgument(0);
            saved.setId(TRAINING_ID);
            return saved;
        });

        var actual = client.as(trainer.getUser())
                .body(REQUEST)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.OK.value())
                .extract().asString();

        assertThat(actual).isEmpty();

        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION);
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(userRepository).findLockedById(TRAINER_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(userRepository).findLockedById(TRAINEE_USER_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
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

        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(traineeRepository.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of(existing));

        var actual = client.as(trainer.getUser())
                .body(REQUEST)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.CONFLICT.value())
                .extract().as(ProblemDetail.class);

        var detail = "Trainer already has a training at that time: 'Existing WOD' (%s - %s)."
                .formatted(existingDate, existingDate.plusMinutes(TestEntities.DURATION_MINUTES));

        var expected = TestProblems.trainingCannotBeScheduled(detail, "/trainings");
        assertThat(actual).isEqualTo(expected);

        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verify(trainingRepository).findAllByTrainer(trainer);
        verify(trainingRepository, never()).save(any());
    }

    @Test
    void add_notAssignedTrainer_returnsConflictAndSavesNothing() {
        trainee.getTrainers().clear();
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(traineeRepository.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));

        var actual = client.as(trainer.getUser())
                .body(REQUEST)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.CONFLICT.value())
                .extract().as(ProblemDetail.class);

        var detail = "Trainer is not assigned to the trainee.";
        var expected = TestProblems.trainingCannotBeScheduled(detail, "/trainings");

        assertThat(actual).isEqualTo(expected);

        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void add_callerIsTrainee_returnsForbiddenAndSavesNothing() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINEE_USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        var actual = client.as(trainee.getUser())
                .body(REQUEST)
                .when().post("/trainings")
                .then().statusCode(HttpStatus.FORBIDDEN.value())
                .extract().as(ProblemDetail.class);

        var expected = TestProblems.accessDenied("/trainings");
        assertThat(actual).isEqualTo(expected);

        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINEE_USER_ID, TOKEN_VERSION);
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void getTrainingTypes_callerIsTrainee_returnsEveryType() {
        var types = List.of(TestEntities.bodyBuilding(), TestEntities.crossfit(), TestEntities.fitness());
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINEE_USER_ID, TOKEN_VERSION))
                .thenReturn(true);
        when(trainingTypeRepository.findAll()).thenReturn(types);

        var actual = client.as(trainee.getUser())
                .when().get("/trainings/training-types")
                .then().statusCode(HttpStatus.OK.value())
                .extract().as(TrainingTypes.class);

        var expected = new TrainingTypes(List.of(
                new TrainingTypeReference(1, TrainingType.BODY_BUILDING),
                new TrainingTypeReference(2, TrainingType.CROSSFIT),
                new TrainingTypeReference(3, TrainingType.FITNESS)));
        assertThat(actual).isEqualTo(expected);

        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINEE_USER_ID, TOKEN_VERSION);
        verify(trainingTypeRepository).findAll();
    }

    @Test
    void getTrainingTypes_callerIsTrainer_returnsForbidden() {
        when(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION))
                .thenReturn(true);

        var actual = client.as(trainer.getUser())
                .when().get("/trainings/training-types")
                .then().statusCode(HttpStatus.FORBIDDEN.value())
                .extract().as(ProblemDetail.class);

        var expected = TestProblems.accessDenied("/trainings/training-types");
        assertThat(actual).isEqualTo(expected);

        verify(userRepository)
                .existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(TRAINER_USER_ID, TOKEN_VERSION);
        verifyNoInteractions(trainingTypeRepository);
    }
}
