package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.client.enums.ActionType;
import gym.enums.TrainingType;
import gym.dto.request.AddTraining;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.dto.response.Training;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.dto.response.Trainings;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingRepository;
import gym.repository.TrainingTypeRepository;
import gym.repository.UserRepository;
import gym.service.exception.CannotScheduleTrainingException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.event.TrainingAddedEvent;
import gym.service.mapper.AnalyticsEventMapper;
import gym.service.mapper.GymMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    private static final Long TRAINEE_ID = 1L;
    private static final Long TRAINER_ID = 2L;
    private static final Long TRAINING_ID = 3L;
    private static final Long TRAINEE_USER_ID = 4L;
    private static final Long TRAINER_USER_ID = 5L;
    private static final String TRAINEE = "John_Smith";
    private static final String TRAINER = "Anna_Lee";
    private static final LocalDateTime START = LocalDate.now().plusWeeks(1).atTime(10, 0);
    private static final int ONE_HOUR = 60;
    private static final String TOKEN = "access-token";
    private static final String TRACE_ID = "11111111-2222-3333-4444-555555555555";
    private static final LocalDateTime END = START.plusMinutes(ONE_HOUR);

    @Mock
    private TrainingRepository trainingRepository;
    @Mock
    private TraineeRepository traineeRepository;
    @Mock
    private TrainerRepository trainerRepository;
    @Mock
    private TrainingTypeRepository trainingTypeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private TrainingService service;

    @BeforeEach
    void setUp() {
        service = new TrainingService(
                trainingRepository,
                traineeRepository,
                trainerRepository,
                trainingTypeRepository,
                userRepository,
                new GymMapper(),
                new AnalyticsEventMapper(),
                eventPublisher);
    }

    private static TrainingTypeEntity crossfit() {
        TrainingTypeEntity entity = mock(TrainingTypeEntity.class);
        lenient().when(entity.getTrainingType()).thenReturn(TrainingType.CROSSFIT);
        return entity;
    }

    private static UserEntity user(String username, boolean isActive) {
        var user = new UserEntity();
        user.setFirstName("Name");
        user.setLastName("Surname");
        user.setPassword("secret12345");
        user.setActive(isActive);
        user.setUsername(username);
        user.setBaseUsername(username);
        user.setUsernameSuffix(0);
        return user;
    }

    private TraineeEntity stubTrainee(boolean isActive) {
        var trainee = new TraineeEntity();
        trainee.setId(TRAINEE_ID);
        trainee.setUser(user(TRAINEE, isActive));
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_ID)).thenReturn(Optional.of(() -> TRAINEE_USER_ID));
        when(traineeRepository.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        return trainee;
    }

    private TrainerEntity stubTrainer(boolean isActive) {
        var trainer = new TrainerEntity();
        trainer.setId(TRAINER_ID);
        trainer.setUser(user(TRAINER, isActive));
        trainer.setSpecialization(crossfit());
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ID)).thenReturn(Optional.of(() -> TRAINER_USER_ID));
        when(trainerRepository.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        return trainer;
    }

    private static AddTraining request() {
        return new AddTraining(TRAINEE_ID, TRAINER_ID, "Morning", START, ONE_HOUR);
    }

    private static TrainingEntity existingTraining(LocalDateTime start, int durationMinutes) {
        var training = new TrainingEntity();
        training.setTrainingName("Existing");
        training.setTrainingDate(start);
        training.setTrainingDurationMinutes(durationMinutes);
        return training;
    }

    @Test
    void addTraining_free_savesTrainingWithTrainerSpecialization() {
        TraineeEntity trainee = stubTrainee(true);
        TrainerEntity trainer = stubTrainer(true);
        trainee.getTrainers().add(trainer);
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of());
        when(trainingRepository.findAllByTrainee(trainee)).thenReturn(List.of());
        when(trainingRepository.save(any())).then(invocation -> {
            TrainingEntity training = invocation.getArgument(0);
            training.setId(TRAINING_ID);
            return training;
        });

        Training result = service.addTraining(TOKEN, TRACE_ID, request());

        var expectedTrainee = new Trainee(TRAINEE_ID, TRAINEE, "Name", "Surname", null, null, null);
        var expectedTrainer = new Trainer(TRAINER_ID, TRAINER, "Name", "Surname", TrainingType.CROSSFIT, null);
        var expectedTraining = new Training(
                TRAINING_ID, expectedTrainee, expectedTrainer, "Morning", TrainingType.CROSSFIT, START, ONE_HOUR);
        assertEquals(expectedTraining, result);
        verify(trainingRepository).save(argThat(t -> t.getTrainee() == trainee
                && t.getTrainer() == trainer
                && t.getTrainingType() == trainer.getSpecialization()
                && t.getTrainingDurationMinutes() == ONE_HOUR));
        verify(eventPublisher).publishEvent(argThat((TrainingAddedEvent event) ->
                event.accessToken().equals(TOKEN)
                        && event.training().trainerUsername().equals(TRAINER)
                        && event.training().actionType() == ActionType.ADD
                        && event.training().trainingDurationMinutes() == ONE_HOUR));
        var inOrder = inOrder(
                userRepository, traineeRepository, trainerRepository, trainingRepository);
        inOrder.verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        inOrder.verify(userRepository).findLockedById(TRAINER_USER_ID);
        inOrder.verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        inOrder.verify(userRepository).findLockedById(TRAINEE_USER_ID);
        inOrder.verify(traineeRepository).findById(TRAINEE_ID);
        inOrder.verify(trainerRepository).findById(TRAINER_ID);
        inOrder.verify(trainingRepository).findAllByTrainer(trainer);
        inOrder.verify(trainingRepository).findAllByTrainee(trainee);
        verify(trainer.getSpecialization(), times(2)).getTrainingType();
    }

    @Test
    void addTraining_trainerScheduleOverlaps_throwsAndSavesNothing() {
        TraineeEntity trainee = stubTrainee(true);
        TrainerEntity trainer = stubTrainer(true);
        trainee.getTrainers().add(trainer);
        var overlapping = existingTraining(START.plusMinutes(30), ONE_HOUR);
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of(overlapping));

        assertThrows(CannotScheduleTrainingException.class, () -> service.addTraining(TOKEN, TRACE_ID, request()));

        verify(trainingRepository, never()).save(any());
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(userRepository).findLockedById(TRAINER_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(userRepository).findLockedById(TRAINEE_USER_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verify(trainingRepository).findAllByTrainer(trainer);
        verify(trainer.getSpecialization(), never()).getTrainingType();
    }

    @Test
    void addTraining_traineeScheduleOverlaps_throwsAndSavesNothing() {
        TraineeEntity trainee = stubTrainee(true);
        TrainerEntity trainer = stubTrainer(true);
        trainee.getTrainers().add(trainer);
        var overlapping = existingTraining(START.minusMinutes(30), ONE_HOUR);
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of());
        when(trainingRepository.findAllByTrainee(trainee)).thenReturn(List.of(overlapping));

        assertThrows(CannotScheduleTrainingException.class, () -> service.addTraining(TOKEN, TRACE_ID, request()));

        verify(trainingRepository, never()).save(any());
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(userRepository).findLockedById(TRAINER_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(userRepository).findLockedById(TRAINEE_USER_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verify(trainingRepository).findAllByTrainer(trainer);
        verify(trainingRepository).findAllByTrainee(trainee);
        verify(trainer.getSpecialization(), never()).getTrainingType();
    }

    @Test
    void addTraining_backToBackWithExisting_savesTraining() {
        TraineeEntity trainee = stubTrainee(true);
        TrainerEntity trainer = stubTrainer(true);
        trainee.getTrainers().add(trainer);
        var endsAtStart = existingTraining(START.minusHours(1), ONE_HOUR);
        var startsAtEnd = existingTraining(END, ONE_HOUR);
        when(trainingRepository.findAllByTrainer(trainer)).thenReturn(List.of(endsAtStart));
        when(trainingRepository.findAllByTrainee(trainee)).thenReturn(List.of(startsAtEnd));
        when(trainingRepository.save(any())).then(invocation -> {
            TrainingEntity training = invocation.getArgument(0);
            training.setId(TRAINING_ID);
            return training;
        });

        Training result = service.addTraining(TOKEN, TRACE_ID, request());

        var expectedTrainee = new Trainee(TRAINEE_ID, TRAINEE, "Name", "Surname", null, null, null);
        var expectedTrainer = new Trainer(TRAINER_ID, TRAINER, "Name", "Surname", TrainingType.CROSSFIT, null);
        var expectedTraining = new Training(
                TRAINING_ID, expectedTrainee, expectedTrainer, "Morning", TrainingType.CROSSFIT, START, ONE_HOUR);
        assertEquals(expectedTraining, result);
        verify(trainingRepository).save(any());
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(userRepository).findLockedById(TRAINER_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(userRepository).findLockedById(TRAINEE_USER_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verify(trainingRepository).findAllByTrainer(trainer);
        verify(trainingRepository).findAllByTrainee(trainee);
        verify(trainer.getSpecialization(), times(2)).getTrainingType();
    }

    @Test
    void addTraining_unassignedTrainer_throwsAndSavesNothing() {
        stubTrainee(true);
        TrainerEntity trainer = stubTrainer(true);

        assertThrows(CannotScheduleTrainingException.class, () -> service.addTraining(TOKEN, TRACE_ID, request()));

        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(userRepository).findLockedById(TRAINER_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(userRepository).findLockedById(TRAINEE_USER_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verify(trainer.getSpecialization(), never()).getTrainingType();
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void addTraining_inactiveTrainer_throwsCannotSchedule() {
        stubTrainee(true);
        TrainerEntity trainer = stubTrainer(false);

        assertThrows(CannotScheduleTrainingException.class, () -> service.addTraining(TOKEN, TRACE_ID, request()));

        verify(trainingRepository, never()).save(any());
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(userRepository).findLockedById(TRAINER_USER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(userRepository).findLockedById(TRAINEE_USER_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verify(trainerRepository).findById(TRAINER_ID);
        verify(trainer.getSpecialization(), never()).getTrainingType();
    }

    @Test
    void addTraining_unknownTrainee_throwsProfileNotFound() {
        when(trainerRepository.findUserIdByTrainerId(TRAINER_ID)).thenReturn(Optional.empty());
        when(traineeRepository.findUserIdByTraineeId(TRAINEE_ID)).thenReturn(Optional.empty());
        when(traineeRepository.findById(TRAINEE_ID)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> service.addTraining(TOKEN, TRACE_ID, request()));

        verify(trainingRepository, never()).save(any());
        verify(trainerRepository).findUserIdByTrainerId(TRAINER_ID);
        verify(traineeRepository).findUserIdByTraineeId(TRAINEE_ID);
        verify(traineeRepository).findById(TRAINEE_ID);
        verifyNoInteractions(userRepository, eventPublisher);
    }

    @Test
    void getTraineeTrainings_passesFilterToRepository() {
        var from = LocalDate.of(2026, 12, 1);
        var to = LocalDate.of(2026, 12, 3);
        var filter = new TraineeTrainingsFilter(TRAINEE, from, to, "Anna", TrainingType.CROSSFIT);
        when(trainingRepository.findTraineeTrainings(filter)).thenReturn(List.of());

        service.getTraineeTrainings(filter);

        verify(trainingRepository).findTraineeTrainings(filter);
    }

    @Test
    void getTrainerTrainings_mapsFoundTrainings() {
        var trainee = new TraineeEntity();
        trainee.setId(TRAINEE_ID);
        trainee.setUser(user(TRAINEE, true));
        var trainer = new TrainerEntity();
        trainer.setId(TRAINER_ID);
        trainer.setUser(user(TRAINER, true));
        trainer.setSpecialization(crossfit());
        var training = new TrainingEntity();
        training.setId(TRAINING_ID);
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName("Morning");
        training.setTrainingType(crossfit());
        training.setTrainingDate(START);
        training.setTrainingDurationMinutes(ONE_HOUR);
        
        var filter = new TrainerTrainingsFilter(TRAINER, null, null, "John");
        when(trainingRepository.findTrainerTrainings(filter)).thenReturn(List.of(training));

        Trainings result = service.getTrainerTrainings(filter);

        var expectedTrainee = new Trainee(TRAINEE_ID, TRAINEE, "Name", "Surname", null, null, null);
        var expectedTrainer = new Trainer(TRAINER_ID, TRAINER, "Name", "Surname", TrainingType.CROSSFIT, null);
        var expectedTraining = new Training(
                TRAINING_ID, expectedTrainee, expectedTrainer, "Morning", TrainingType.CROSSFIT, START, ONE_HOUR);
        assertEquals(new Trainings(List.of(expectedTraining)), result);
        verify(trainingRepository).findTrainerTrainings(filter);
        verify(trainer.getSpecialization()).getTrainingType();
        verify(training.getTrainingType()).getTrainingType();
    }

    @Test
    void getTrainingTypes_returnsAllTypes() {
        var fitness = new TrainingTypeEntity();
        fitness.setId(3L);
        fitness.setTrainingType(TrainingType.FITNESS);
        when(trainingTypeRepository.findAll()).thenReturn(List.of(fitness));

        TrainingTypes result = service.getTrainingTypes();

        var expectedReference = new TrainingTypeReference(3L, TrainingType.FITNESS);
        assertEquals(new TrainingTypes(List.of(expectedReference)), result);
        verify(trainingTypeRepository).findAll();
    }
}
