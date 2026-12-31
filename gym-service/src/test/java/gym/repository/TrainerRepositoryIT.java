package gym.repository;

import gym.data.TrainerEntity;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import gym.repository.util.RepositoryITUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class TrainerRepositoryIT {

    private final TrainerRepository trainerRepository;
    private final TestEntityManager entityManager;

    TrainerRepositoryIT(TrainerRepository trainerRepository, TestEntityManager entityManager) {
        this.trainerRepository = trainerRepository;
        this.entityManager = entityManager;
    }

    @Test
    void findByUsername_existingTrainer_returnsTrainer() {
        var trainer = persist(RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT));

        var found = trainerRepository.findByUsername("Anna_Lee").orElseThrow();

        assertEquals(trainer.getId(), found.getId());
        assertEquals("Anna_Lee", found.getUser().getUsername());
        assertEquals(TrainingType.CROSSFIT, found.getSpecialization().getTrainingType());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        persist(RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT));

        assertTrue(trainerRepository.findByUsername("Leo_Stone").isEmpty());
    }

    @Test
    void findUserIdByTrainerId_existingTrainer_returnsIdOfItsUser() {
        entityManager.persist(RepositoryITUtil.buildUserEntity("Kate_Green", Role.TRAINEE));
        var trainer = persist(RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT));

        var found = trainerRepository.findUserIdByTrainerId(trainer.getId()).orElseThrow();

        assertEquals(trainer.getUser().getId(), found.getUserId());
    }

    @Test
    void findUserIdByTrainerId_unknownId_returnsEmpty() {
        assertTrue(trainerRepository.findUserIdByTrainerId(999L).isEmpty());
    }

    @Test
    void findAllByIds_unknownIdAmongIds_returnsOnlyRequestedExistingTrainers() {
        var annaLee = persist(RepositoryITUtil.buildTrainerEntity("Anna_Lee", TrainingType.CROSSFIT));
        var markBrown = persist(RepositoryITUtil.buildTrainerEntity("Mark_Brown", TrainingType.FITNESS));
        persist(RepositoryITUtil.buildTrainerEntity("Sara_Connor", TrainingType.CROSSFIT));

        var ids = Set.of(annaLee.getId(), markBrown.getId(), 999L);
        var found = trainerRepository.findAllByIds(ids);

        assertEquals(2, found.size());
        assertEquals(Set.of(annaLee, markBrown), Set.copyOf(found));
    }

    private TrainerEntity persist(TrainerEntity trainer) {
        entityManager.persistAndFlush(trainer);
        entityManager.clear();
        return trainer;
    }
}
