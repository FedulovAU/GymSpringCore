package gym.repository;

import gym.data.TrainingTypeEntity;
import gym.enums.TrainingType;
import org.hibernate.SessionFactory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TrainingTypeRepository extends JpaRepository<TrainingTypeEntity, Long> {

    Optional<TrainingTypeEntity> findByTrainingType(TrainingType trainingType);

    @Query("select tt from TrainingTypeEntity tt order by tt.id")
    List<TrainingTypeEntity> findAll();
}
