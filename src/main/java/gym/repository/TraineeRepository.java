package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.Credentials;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TraineeRepository extends JpaRepository<TraineeEntity, Long> {

    @Query("""
            select new gym.dto.request.Credentials(u.username, u.password)
            from TraineeEntity t join t.user u
            where u.username = :username and u.isActive = true
            """)
    Optional<Credentials> findCredentials(String username);

    @Query("select t from TraineeEntity t join fetch t.user u where u.username = :username")
    Optional<TraineeEntity> findByUsername(String username);

    @Query("""
            select trainer from TrainerEntity trainer
            join fetch trainer.user u
            join fetch trainer.specialization
            where u.isActive = true and trainer not in (
                select at from TraineeEntity trainee join trainee.trainers at
                where trainee.user.username = :traineeUsername)
            """)
    List<TrainerEntity> findTrainersNotAssigned(String traineeUsername);
}
