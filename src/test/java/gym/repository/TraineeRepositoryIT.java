package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.UserEntity;
import gym.integration.RepositoryIT;
import gym.integration.TestEntities;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.List;

import static gym.repository.RepositoryITPreconditionsUtil.TRAINEE_JOHN_SMITH_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.TRAINING_DATE;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_ID;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.traineeJohnSmith;
import static gym.repository.RepositoryITPreconditionsUtil.trainerAnnaLee;
import static gym.repository.RepositoryITPreconditionsUtil.trainerMarkBrown;
import static gym.repository.RepositoryITPreconditionsUtil.trainerSaraConnor;
import static gym.repository.RepositoryITPreconditionsUtil.userKateGreen;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class TraineeRepositoryIT {

    private final TraineeRepository traineeRepository;
    private final TestEntityManager entityManager;

    TraineeRepositoryIT(TraineeRepository traineeRepository, TestEntityManager entityManager) {
        this.traineeRepository = traineeRepository;
        this.entityManager = entityManager;
    }

    @Test
    void findByUsername_existingTrainee_returnsTrainee() {
        var trainee = entityManager.persist(traineeJohnSmith());
        flushAndClear();

        var found = traineeRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME).orElseThrow();

        assertEquals(trainee.getId(), found.getId());
        assertEquals(TRAINEE_JOHN_SMITH_USERNAME, found.getUser().getUsername());
        assertEquals(TestEntities.BIRTH_DATE, found.getDateOfBirth());
        assertEquals(TestEntities.ADDRESS, found.getAddress());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        entityManager.persist(traineeJohnSmith());
        flushAndClear();

        assertTrue(traineeRepository.findByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findUserIdByTraineeId_existingTrainee_returnsIdOfItsUser() {
        entityManager.persist(userKateGreen());
        var trainee = entityManager.persist(traineeJohnSmith());
        flushAndClear();

        var found = traineeRepository.findUserIdByTraineeId(trainee.getId()).orElseThrow();

        assertEquals(trainee.getUser().getId(), found.getUserId());
    }

    @Test
    void findUserIdByTraineeId_unknownId_returnsEmpty() {
        assertTrue(traineeRepository.findUserIdByTraineeId(UNKNOWN_ID).isEmpty());
    }

    @Test
    void findTrainersNotAssigned_assignedAndInactiveTrainers_returnsOnlyActiveNotAssigned() {
        var assigned = entityManager.persist(trainerAnnaLee());
        var notAssigned = entityManager.persist(trainerMarkBrown());
        var inactive = trainerSaraConnor();
        inactive.getUser().setActive(false);
        entityManager.persist(inactive);
        var trainee = traineeJohnSmith();
        trainee.getTrainers().add(assigned);
        entityManager.persist(trainee);
        flushAndClear();

        var found = traineeRepository.findTrainersNotAssigned(TRAINEE_JOHN_SMITH_USERNAME);

        assertEquals(List.of(notAssigned), found);
    }

    @Test
    void delete_traineeWithTraining_deletesUserAndTrainingButKeepsTrainer() {
        var trainer = entityManager.persist(trainerAnnaLee());
        var trainee = traineeJohnSmith();
        trainee.getTrainers().add(trainer);
        entityManager.persist(trainee);
        var training = TestEntities.training(trainee, trainer, "Morning WOD", TRAINING_DATE);
        entityManager.persist(training);
        flushAndClear();

        traineeRepository.delete(traineeRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME).orElseThrow());
        flushAndClear();

        assertNull(entityManager.find(TraineeEntity.class, trainee.getId()));
        assertNull(entityManager.find(UserEntity.class, trainee.getUser().getId()));
        assertNull(entityManager.find(TrainingEntity.class, training.getId()));
        assertNotNull(entityManager.find(TrainerEntity.class, trainer.getId()));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
