package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TrainingRepository
        extends JpaRepository<TrainingEntity, Long>, JpaSpecificationExecutor<TrainingEntity> {

    default List<TrainingEntity> findTraineeTrainings(TraineeTrainingsFilter filter) {
        return findAll(TrainingSpecifications.matching(filter));
    }

    default List<TrainingEntity> findTrainerTrainings(TrainerTrainingsFilter filter) {
        return findAll(TrainingSpecifications.matching(filter));
    }

    @Query("""
            select t from TrainingEntity t
            join fetch t.trainee te join fetch te.user
            join fetch t.trainer tr join fetch tr.user join fetch tr.specialization
            join fetch t.trainingType
            where t.trainee = :trainee
            """)
    List<TrainingEntity> findAllByTrainee(TraineeEntity trainee);

    @Query("""
            select t from TrainingEntity t
            join fetch t.trainee te join fetch te.user
            join fetch t.trainer tr join fetch tr.user join fetch tr.specialization
            join fetch t.trainingType
            where t.trainer = :trainer
            """)
    List<TrainingEntity> findAllByTrainer(TrainerEntity trainer);
}
