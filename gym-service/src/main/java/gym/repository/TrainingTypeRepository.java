package gym.repository;

import gym.data.TrainingTypeEntity;
import gym.enums.TrainingType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TrainingTypeRepository extends JpaRepository<TrainingTypeEntity, Long> {

    @Query("select tt from TrainingTypeEntity tt where tt.trainingType = :trainingType")
    Optional<TrainingTypeEntity> findByTrainingType(TrainingType trainingType);
}
