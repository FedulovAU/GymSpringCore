package gym.repository;

import gym.data.TrainerEntity;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static gym.repository.RepositoryITPreconditionsUtil.TRAINER_ANNA_LEE_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_ID;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.trainerAnnaLee;
import static gym.repository.RepositoryITPreconditionsUtil.trainerMarkBrown;
import static gym.repository.RepositoryITPreconditionsUtil.trainerSaraConnor;
import static gym.repository.RepositoryITPreconditionsUtil.userKateGreen;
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
        var trainer = persist(trainerAnnaLee());

        var found = trainerRepository.findByUsername(TRAINER_ANNA_LEE_USERNAME).orElseThrow();

        assertEquals(trainer.getId(), found.getId());
        assertEquals(TRAINER_ANNA_LEE_USERNAME, found.getUser().getUsername());
        assertEquals(TrainingType.CROSSFIT, found.getSpecialization().getTrainingType());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        persist(trainerAnnaLee());

        assertTrue(trainerRepository.findByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findUserIdByTrainerId_existingTrainer_returnsIdOfItsUser() {
        entityManager.persist(userKateGreen());
        var trainer = persist(trainerAnnaLee());

        var found = trainerRepository.findUserIdByTrainerId(trainer.getId()).orElseThrow();

        assertEquals(trainer.getUser().getId(), found.getUserId());
    }

    @Test
    void findUserIdByTrainerId_unknownId_returnsEmpty() {
        assertTrue(trainerRepository.findUserIdByTrainerId(UNKNOWN_ID).isEmpty());
    }

    @Test
    void findAllByIds_unknownIdAmongIds_returnsOnlyRequestedExistingTrainers() {
        var trainerAnnaLee = persist(trainerAnnaLee());
        var trainerMarkBrown = persist(trainerMarkBrown());
        persist(trainerSaraConnor());

        var ids = Set.of(trainerAnnaLee.getId(), trainerMarkBrown.getId(), UNKNOWN_ID);
        var found = trainerRepository.findAllByIds(ids);

        assertEquals(2, found.size());
        assertEquals(Set.of(trainerAnnaLee, trainerMarkBrown), Set.copyOf(found));
    }

    private TrainerEntity persist(TrainerEntity trainer) {
        entityManager.persistAndFlush(trainer);
        entityManager.clear();
        return trainer;
    }
}
