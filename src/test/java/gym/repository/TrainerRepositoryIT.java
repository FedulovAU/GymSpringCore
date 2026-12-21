package gym.repository;

import gym.data.TrainerEntity;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import gym.integration.TestEntities;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class TrainerRepositoryIT {

    private static final String USERNAME = "Anna_Lee";
    private static final String UNKNOWN_USERNAME = "Mia_Wong";
    private static final Long UNKNOWN_ID = 999L;

    private final TrainerRepository trainerRepository;
    private final TestEntityManager entityManager;

    TrainerRepositoryIT(TrainerRepository trainerRepository, TestEntityManager entityManager) {
        this.trainerRepository = trainerRepository;
        this.entityManager = entityManager;
    }

    @Test
    void findByUsername_existingTrainer_returnsTrainer() {
        var trainer = persist("Anna", "Lee");

        var found = trainerRepository.findByUsername(USERNAME).orElseThrow();

        assertEquals(trainer.getId(), found.getId());
        assertEquals(USERNAME, found.getUser().getUsername());
        assertEquals(TrainingType.CROSSFIT, found.getSpecialization().getTrainingType());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        persist("Anna", "Lee");

        assertTrue(trainerRepository.findByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findUserIdByTrainerId_existingTrainer_returnsIdOfItsUser() {
        entityManager.persist(TestEntities.user("Kate", "Green", Role.TRAINEE));
        var trainer = persist("Anna", "Lee");

        var found = trainerRepository.findUserIdByTrainerId(trainer.getId()).orElseThrow();

        assertEquals(trainer.getUser().getId(), found.getUserId());
    }

    @Test
    void findUserIdByTrainerId_unknownId_returnsEmpty() {
        assertTrue(trainerRepository.findUserIdByTrainerId(UNKNOWN_ID).isEmpty());
    }

    @Test
    void findAllByIds_unknownIdAmongIds_returnsOnlyRequestedExistingTrainers() {
        var anna = persist("Anna", "Lee");
        var mark = persist("Mark", "Brown");
        persist("Sara", "Connor");

        var found = trainerRepository.findAllByIds(Set.of(anna.getId(), mark.getId(), UNKNOWN_ID));

        assertEquals(2, found.size());
        assertEquals(Set.of(anna, mark), Set.copyOf(found));
    }

    private TrainerEntity persist(String firstName, String lastName) {
        var trainer = TestEntities.trainer(firstName, lastName, TestEntities.crossfit());
        entityManager.persistAndFlush(trainer);
        entityManager.clear();
        return trainer;
    }
}
