package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import gym.repository.util.RepositoryITUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class TrainingRepositoryIT {

    private static final LocalDate FROM = LocalDate.of(2030, 1, 10);
    private static final LocalDate TO = LocalDate.of(2030, 1, 11);
    private static final LocalDateTime BEFORE_PERIOD = LocalDateTime.of(2030, 1, 9, 23, 59);
    private static final LocalDateTime PERIOD_START = LocalDateTime.of(2030, 1, 10, 0, 0);
    private static final LocalDateTime PERIOD_END = LocalDateTime.of(2030, 1, 11, 23, 59);
    private static final LocalDateTime AFTER_PERIOD = LocalDateTime.of(2030, 1, 12, 0, 0);

    private final TrainingRepository trainingRepository;
    private final TestEntityManager entityManager;

    private TraineeEntity traineeJohnSmith;
    private TrainerEntity trainerAnnaLee;

    TrainingRepositoryIT(TrainingRepository trainingRepository, TestEntityManager entityManager) {
        this.trainingRepository = trainingRepository;
        this.entityManager = entityManager;
    }

    @BeforeEach
    void setUp() {
        traineeJohnSmith = entityManager.persist(RepositoryITUtil.buildTraineeEntity("John_Smith"));
        trainerAnnaLee = entityManager.persist(
                RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT));
        var traineeMiaWong = entityManager.persist(RepositoryITUtil.buildTraineeEntity("Mia_Wong"));
        var trainerMarkBrown = entityManager.persist(
                RepositoryITUtil.buildTrainerEntity("Mark_Brown", TrainingType.FITNESS));

        entityManager.persist(
                RepositoryITUtil.buildTrainingEntity(traineeJohnSmith, trainerAnnaLee, "John before", BEFORE_PERIOD));
        entityManager.persist(
                RepositoryITUtil.buildTrainingEntity(traineeJohnSmith, trainerAnnaLee, "John start", PERIOD_START));
        entityManager.persist(
                RepositoryITUtil.buildTrainingEntity(traineeJohnSmith, trainerMarkBrown, "John end", PERIOD_END));
        entityManager.persist(
                RepositoryITUtil.buildTrainingEntity(traineeJohnSmith, trainerMarkBrown, "John after", AFTER_PERIOD));
        entityManager.persist(
                RepositoryITUtil.buildTrainingEntity(traineeMiaWong, trainerAnnaLee, "Mia start", PERIOD_START));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findTraineeTrainings_onlyUsername_returnsAllTrainingsOfTrainee() {
        var filter = new TraineeTrainingsFilter("John_Smith", null, null, null, null);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John after", "John before", "John end", "John start"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_period_includesBothBoundaryDays() {
        var filter = new TraineeTrainingsFilter("John_Smith", FROM, TO, null, null);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John end", "John start"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_trainerFirstOrLastName_returnsTrainingsWithTrainer() {
        var firstNameFilter = new TraineeTrainingsFilter("John_Smith", null, null, "Anna", null);
        var lastNameFilter = new TraineeTrainingsFilter("John_Smith", null, null, "Brown", null);

        var byFirstName = trainingRepository.findTraineeTrainings(firstNameFilter);
        var byLastName = trainingRepository.findTraineeTrainings(lastNameFilter);

        assertEquals(List.of("John before", "John start"), sortedNames(byFirstName));
        assertEquals(List.of("John after", "John end"), sortedNames(byLastName));
    }

    @Test
    void findTraineeTrainings_trainingType_returnsTrainingsOfType() {
        var filter = new TraineeTrainingsFilter("John_Smith", null, null, null, TrainingType.FITNESS);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John after", "John end"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_unknownUsername_returnsEmpty() {
        var filter = new TraineeTrainingsFilter("Leo_Stone", null, null, null, null);

        assertTrue(trainingRepository.findTraineeTrainings(filter).isEmpty());
    }

    @Test
    void findTrainerTrainings_onlyUsername_returnsAllTrainingsOfTrainer() {
        var filter = new TrainerTrainingsFilter("Anna_Lee", null, null, null);

        var found = trainingRepository.findTrainerTrainings(filter);

        assertEquals(List.of("John before", "John start", "Mia start"), sortedNames(found));
    }

    @Test
    void findTrainerTrainings_periodAndTraineeName_returnsMatchingTrainings() {
        var filter = new TrainerTrainingsFilter("Anna_Lee", FROM, TO, "Smith");

        var found = trainingRepository.findTrainerTrainings(filter);

        assertEquals(List.of("John start"), sortedNames(found));
    }

    @Test
    void findTrainerTrainings_unknownUsername_returnsEmpty() {
        var filter = new TrainerTrainingsFilter("Leo_Stone", null, null, null);

        assertTrue(trainingRepository.findTrainerTrainings(filter).isEmpty());
    }

    @Test
    void findAllByTrainee_otherTraineeHasTrainings_returnsOnlyTrainingsOfTrainee() {
        var found = trainingRepository.findAllByTrainee(traineeJohnSmith);

        assertEquals(List.of("John after", "John before", "John end", "John start"), sortedNames(found));
    }

    @Test
    void findAllByTrainer_otherTrainerHasTrainings_returnsOnlyTrainingsOfTrainer() {
        var found = trainingRepository.findAllByTrainer(trainerAnnaLee);

        assertEquals(List.of("John before", "John start", "Mia start"), sortedNames(found));
    }

    private static List<String> sortedNames(List<TrainingEntity> trainings) {
        return trainings.stream()
                .map(TrainingEntity::getTrainingName)
                .sorted()
                .toList();
    }
}
