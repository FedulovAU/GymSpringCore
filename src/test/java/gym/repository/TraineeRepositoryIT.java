package gym.repository;

import gym.data.AuthenticationStateEntity;
import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.UserEntity;
import gym.enums.Role;
import gym.integration.RepositoryIT;
import gym.integration.TestEntities;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class TraineeRepositoryIT {

    private static final String USERNAME = "John_Smith";
    private static final String UNKNOWN_USERNAME = "Mia_Wong";
    private static final Long UNKNOWN_ID = 999L;
    private static final LocalDateTime TRAINING_DATE = LocalDateTime.of(2030, 1, 10, 9, 0);

    private final TraineeRepository traineeRepository;
    private final TestEntityManager entityManager;

    TraineeRepositoryIT(TraineeRepository traineeRepository, TestEntityManager entityManager) {
        this.traineeRepository = traineeRepository;
        this.entityManager = entityManager;
    }

    @Test
    void findByUsername_existingTrainee_returnsTrainee() {
        var trainee = entityManager.persist(trainee());
        flushAndClear();

        var found = traineeRepository.findByUsername(USERNAME).orElseThrow();

        assertEquals(trainee.getId(), found.getId());
        assertEquals(USERNAME, found.getUser().getUsername());
        assertEquals(TestEntities.BIRTH_DATE, found.getDateOfBirth());
        assertEquals(TestEntities.ADDRESS, found.getAddress());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        entityManager.persist(trainee());
        flushAndClear();

        assertTrue(traineeRepository.findByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findUserIdByTraineeId_existingTrainee_returnsIdOfItsUser() {
        entityManager.persist(TestEntities.user("Kate", "Green", Role.TRAINEE));
        var trainee = entityManager.persist(trainee());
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
        var assigned = entityManager.persist(trainer("Anna", "Lee"));
        var notAssigned = entityManager.persist(trainer("Mark", "Brown"));
        var inactive = trainer("Sara", "Connor");
        inactive.getUser().setActive(false);
        entityManager.persist(inactive);
        var trainee = trainee();
        trainee.getTrainers().add(assigned);
        entityManager.persist(trainee);
        flushAndClear();

        var found = traineeRepository.findTrainersNotAssigned(USERNAME);

        assertEquals(List.of(notAssigned), found);
    }

    @Test
    void delete_traineeWithTraining_deletesUserStateAndTrainingButKeepsTrainer() {
        var trainer = entityManager.persist(trainer("Anna", "Lee"));
        var trainee = trainee();
        trainee.getTrainers().add(trainer);
        entityManager.persist(trainee);
        var training = TestEntities.training(trainee, trainer, "Morning WOD", TRAINING_DATE);
        entityManager.persist(training);
        flushAndClear();

        traineeRepository.delete(traineeRepository.findByUsername(USERNAME).orElseThrow());
        flushAndClear();

        assertNull(entityManager.find(TraineeEntity.class, trainee.getId()));
        assertNull(entityManager.find(UserEntity.class, trainee.getUser().getId()));
        var stateId = trainee.getUser().getAuthenticationState().getId();
        assertNull(entityManager.find(AuthenticationStateEntity.class, stateId));
        assertNull(entityManager.find(TrainingEntity.class, training.getId()));
        assertNotNull(entityManager.find(TrainerEntity.class, trainer.getId()));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static TraineeEntity trainee() {
        return TestEntities.trainee("John", "Smith");
    }

    private static TrainerEntity trainer(String firstName, String lastName) {
        return TestEntities.trainer(firstName, lastName, TestEntities.crossfit());
    }
}
