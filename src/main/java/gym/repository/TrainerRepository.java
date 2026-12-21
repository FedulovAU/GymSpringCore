package gym.repository;

import gym.data.TrainerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TrainerRepository extends JpaRepository<TrainerEntity, Long> {

    @Query("""
            select t from TrainerEntity t
            join fetch t.user u
            join fetch t.specialization
            where u.username = :username
            """)
    Optional<TrainerEntity> findByUsername(String username);

    @Query("select trainer.user.id as userId from TrainerEntity trainer where trainer.id = :trainerId")
    Optional<UserIdView> findUserIdByTrainerId(Long trainerId);

    @Query("""
            select t from TrainerEntity t
            join fetch t.user
            join fetch t.specialization
            where t.id in :ids
            """)
    List<TrainerEntity> findAllByIds(Set<Long> ids);
}
