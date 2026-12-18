package gym.repository;

import gym.data.TrainingTypeEntity;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@RepositoryIT
class TrainingTypeRepositoryIT {

    private final TrainingTypeRepository trainingTypeRepository;

    TrainingTypeRepositoryIT(TrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
    }

    @Test
    void findByTrainingType_existingType_returnsType() {
        var found = trainingTypeRepository.findByTrainingType(TrainingType.CROSSFIT).orElseThrow();

        assertEquals(TrainingType.CROSSFIT, found.getTrainingType());
    }

    @Test
    void findAll_schemaTypes_returnsEveryTypeOrderedById() {
        var found = trainingTypeRepository.findAll();

        var ids = found.stream().map(TrainingTypeEntity::getId).toList();
        var types = found.stream().map(TrainingTypeEntity::getTrainingType).toList();
        assertEquals(List.of(1L, 2L, 3L), ids);
        assertEquals(List.of(TrainingType.values()), types);
    }
}
