package gym.repository;

import gym.data.TrainingTypeEntity;
import gym.enums.TrainingType;
import gym.integration.RepositoryIT;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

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
    void findAll_schemaTypes_returnsEveryType() {
        var found = trainingTypeRepository.findAll();

        var ids = found.stream().map(TrainingTypeEntity::getId).collect(Collectors.toSet());
        var types = found.stream().map(TrainingTypeEntity::getTrainingType).collect(Collectors.toSet());
        assertEquals(Set.of(1L, 2L, 3L), ids);
        assertEquals(Set.of(TrainingType.values()), types);
        assertEquals(TrainingType.values().length, found.size());
    }
}
