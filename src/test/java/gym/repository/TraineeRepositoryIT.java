package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.UserEntity;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import gym.repository.util.RepositoryITUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
        var trainee = entityManager.persist(RepositoryITUtil.buildTraineeEntity("John_Smith"));
        flushAndClear();

        var found = traineeRepository.findByUsername("John_Smith").orElseThrow();

        assertEquals(trainee.getId(), found.getId());
        assertEquals("John_Smith", found.getUser().getUsername());
        assertEquals(LocalDate.of(1990, 5, 17), found.getDateOfBirth());
        assertEquals("12 Oak St", found.getAddress());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        entityManager.persist(RepositoryITUtil.buildTraineeEntity("John_Smith"));
        flushAndClear();

        assertTrue(traineeRepository.findByUsername("Leo_Stone").isEmpty());
    }

    @Test
    void findUserIdByTraineeId_existingTrainee_returnsIdOfItsUser() {
        entityManager.persist(RepositoryITUtil.buildUserEntity("Kate_Green", Role.TRAINEE));
        var trainee = entityManager.persist(RepositoryITUtil.buildTraineeEntity("John_Smith"));
        flushAndClear();

        var found = traineeRepository.findUserIdByTraineeId(trainee.getId()).orElseThrow();

        assertEquals(trainee.getUser().getId(), found.getUserId());
    }

    @Test
    void findUserIdByTraineeId_unknownId_returnsEmpty() {
        assertTrue(traineeRepository.findUserIdByTraineeId(999L).isEmpty());
    }

    @Test
    void findTrainersNotAssigned_assignedAndInactiveTrainers_returnsOnlyActiveNotAssigned() {
        var assigned = RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT);
        var notAssigned = RepositoryITUtil.buildTrainerEntity("Mark_Brown", TrainingType.FITNESS);
        var inactive = RepositoryITUtil.buildTrainerEntity("Sara_Connor", TrainingType.CROSSFIT);
        inactive.getUser().setActive(false);

        var trainee = RepositoryITUtil.buildTraineeEntity("John_Smith");
        trainee.getTrainers().add(assigned);

        entityManager.persist(assigned);
        entityManager.persist(notAssigned);
        entityManager.persist(inactive);
        entityManager.persist(trainee);
        flushAndClear();

        var found = traineeRepository.findTrainersNotAssigned("John_Smith");

        assertEquals(List.of(notAssigned), found);
    }

    @Test
    void delete_traineeWithTraining_deletesUserAndTrainingButKeepsTrainer() {
        var trainer = RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT);
        var trainee = RepositoryITUtil.buildTraineeEntity("John_Smith");
        trainee.getTrainers().add(trainer);

        var trainingDate = LocalDateTime.of(2030, 1, 10, 9, 0);
        var training = RepositoryITUtil.buildTrainingEntity(trainee, trainer, "Morning WOD", trainingDate);

        entityManager.persist(trainer);
        entityManager.persist(trainee);
        entityManager.persist(training);
        flushAndClear();

        traineeRepository.delete(traineeRepository.findByUsername("John_Smith").orElseThrow());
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
