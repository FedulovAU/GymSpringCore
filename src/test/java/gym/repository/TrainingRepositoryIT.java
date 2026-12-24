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

import java.util.List;

import static gym.repository.RepositoryITPreconditionsUtil.AFTER_PERIOD;
import static gym.repository.RepositoryITPreconditionsUtil.BEFORE_PERIOD;
import static gym.repository.RepositoryITPreconditionsUtil.FROM;
import static gym.repository.RepositoryITPreconditionsUtil.PERIOD_END;
import static gym.repository.RepositoryITPreconditionsUtil.PERIOD_START;
import static gym.repository.RepositoryITPreconditionsUtil.TO;
import static gym.repository.RepositoryITPreconditionsUtil.TRAINEE_JOHN_SMITH_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.TRAINER_ANNA_LEE_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.traineeJohnSmith;
import static gym.repository.RepositoryITPreconditionsUtil.traineeMiaWong;
import static gym.repository.RepositoryITPreconditionsUtil.trainerAnnaLee;
import static gym.repository.RepositoryITPreconditionsUtil.trainerMarkBrown;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class TrainingRepositoryIT {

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
        traineeJohnSmith = entityManager.persist(traineeJohnSmith());
        var traineeMiaWong = entityManager.persist(traineeMiaWong());
        trainerAnnaLee = entityManager.persist(trainerAnnaLee());
        var trainerMarkBrown = entityManager.persist(trainerMarkBrown());

        entityManager.persist(TestEntities.training(traineeJohnSmith, trainerAnnaLee, "John before", BEFORE_PERIOD));
        entityManager.persist(TestEntities.training(traineeJohnSmith, trainerAnnaLee, "John start", PERIOD_START));
        entityManager.persist(TestEntities.training(traineeJohnSmith, trainerMarkBrown, "John end", PERIOD_END));
        entityManager.persist(TestEntities.training(traineeJohnSmith, trainerMarkBrown, "John after", AFTER_PERIOD));
        entityManager.persist(TestEntities.training(traineeMiaWong, trainerAnnaLee, "Mia start", PERIOD_START));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findTraineeTrainings_onlyUsername_returnsAllTrainingsOfTrainee() {
        var filter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, null, null, null, null);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John after", "John before", "John end", "John start"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_period_includesBothBoundaryDays() {
        var filter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, FROM, TO, null, null);

        var found = trainingRepository.findTraineeTrainings(filter);

        assertEquals(List.of("John end", "John start"), sortedNames(found));
    }

    @Test
    void findTraineeTrainings_trainerFirstOrLastName_returnsTrainingsWithTrainer() {
        var firstNameFilter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, null, null, "Anna", null);
        var lastNameFilter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, null, null, "Brown", null);

        var byFirstName = trainingRepository.findTraineeTrainings(firstNameFilter);
        var byLastName = trainingRepository.findTraineeTrainings(lastNameFilter);

        assertEquals(List.of("John before", "John start"), sortedNames(byFirstName));
        assertEquals(List.of("John after", "John end"), sortedNames(byLastName));
    }

    @Test
    void findTraineeTrainings_trainingType_returnsTrainingsOfType() {
        var filter = new TraineeTrainingsFilter(TRAINEE_JOHN_SMITH_USERNAME, null, null, null, TrainingType.FITNESS);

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
        var filter = new TrainerTrainingsFilter(TRAINER_ANNA_LEE_USERNAME, null, null, null);

        var found = trainingRepository.findTrainerTrainings(filter);

        assertEquals(List.of("John before", "John start", "Mia start"), sortedNames(found));
    }

    @Test
    void findTrainerTrainings_periodAndTraineeName_returnsMatchingTrainings() {
        var filter = new TrainerTrainingsFilter(TRAINER_ANNA_LEE_USERNAME, FROM, TO, "Smith");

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
