package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import gym.integration.TestEntities;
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
    private static final String JOHN = "John_Smith";
    private static final String ANNA = "Anna_Lee";
    private static final String UNKNOWN_USERNAME = "Leo_Stone";

    private final TrainingRepository trainingRepository;
    private final TestEntityManager entityManager;

    private TraineeEntity john;
    private TrainerEntity anna;

    TrainingRepositoryIT(TrainingRepository trainingRepository, TestEntityManager entityManager) {
        this.trainingRepository = trainingRepository;
        this.entityManager = entityManager;
    }

    @BeforeEach
    void setUp() {
        john = entityManager.persist(TestEntities.trainee("John", "Smith"));
        var mia = entityManager.persist(TestEntities.trainee("Mia", "Wong"));
        anna = entityManager.persist(TestEntities.trainer("Anna", "Lee", TestEntities.crossfit()));
        var sara = entityManager.persist(TestEntities.trainer("Sara", "Connor", TestEntities.fitness()));

        entityManager.persist(TestEntities.training(john, anna, "John before", BEFORE_PERIOD));
        entityManager.persist(TestEntities.training(john, anna, "John start", PERIOD_START));
        entityManager.persist(TestEntities.training(john, sara, "John end", PERIOD_END));
        entityManager.persist(TestEntities.training(john, sara, "John after", AFTER_PERIOD));
        entityManager.persist(TestEntities.training(mia, anna, "Mia start", PERIOD_START));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findTraineeTrainings_onlyUsername_returnsAllTrainingsOfTrainee() {
        var filter = new TraineeTrainingsFilter(JOHN, null, null, null, null);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John after", "John before", "John end", "John start"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_period_includesBothBoundaryDays() {
        var filter = new TraineeTrainingsFilter(JOHN, FROM, TO, null, null);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John end", "John start"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_trainerFirstOrLastName_returnsTrainingsWithTrainer() {
        var firstNameFilter = new TraineeTrainingsFilter(JOHN, null, null, "Anna", null);
        var lastNameFilter = new TraineeTrainingsFilter(JOHN, null, null, "Connor", null);

        var byFirstName = trainingRepository.findTraineeTrainings(firstNameFilter);
        var byLastName = trainingRepository.findTraineeTrainings(lastNameFilter);

        assertEquals(List.of("John before", "John start"), sortedNames(byFirstName));
        assertEquals(List.of("John after", "John end"), sortedNames(byLastName));
    }

    @Test
    void findTraineeTrainings_trainingType_returnsTrainingsOfType() {
        var filter = new TraineeTrainingsFilter(JOHN, null, null, null, TrainingType.FITNESS);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John after", "John end"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_unknownUsername_returnsEmpty() {
        var filter = new TraineeTrainingsFilter(UNKNOWN_USERNAME, null, null, null, null);

        assertTrue(trainingRepository.findTraineeTrainings(filter).isEmpty());
    }

    @Test
    void findTrainerTrainings_onlyUsername_returnsAllTrainingsOfTrainer() {
        var filter = new TrainerTrainingsFilter(ANNA, null, null, null);

        var found = trainingRepository.findTrainerTrainings(filter);

        assertEquals(List.of("John before", "John start", "Mia start"), sortedNames(found));
    }

    @Test
    void findTrainerTrainings_periodAndTraineeName_returnsMatchingTrainings() {
        var filter = new TrainerTrainingsFilter(ANNA, FROM, TO, "Smith");

        var found = trainingRepository.findTrainerTrainings(filter);

        assertEquals(List.of("John start"), sortedNames(found));
    }

    @Test
    void findTrainerTrainings_unknownUsername_returnsEmpty() {
        var filter = new TrainerTrainingsFilter(UNKNOWN_USERNAME, null, null, null);

        assertTrue(trainingRepository.findTrainerTrainings(filter).isEmpty());
    }

    @Test
    void findAllByTrainee_otherTraineeHasTrainings_returnsOnlyTrainingsOfTrainee() {
        var found = trainingRepository.findAllByTrainee(john);

        assertEquals(List.of("John after", "John before", "John end", "John start"), sortedNames(found));
    }

    @Test
    void findAllByTrainer_otherTrainerHasTrainings_returnsOnlyTrainingsOfTrainer() {
        var found = trainingRepository.findAllByTrainer(anna);

        assertEquals(List.of("John before", "John start", "Mia start"), sortedNames(found));
    }

    private static List<String> sortedNames(List<TrainingEntity> trainings) {
        return trainings.stream()
                .map(TrainingEntity::getTrainingName)
                .sorted()
                .toList();
    }
}
