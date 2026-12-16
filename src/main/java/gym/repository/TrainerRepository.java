package gym.repository;

import gym.data.TrainerEntity;
import gym.dto.request.Credentials;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TrainerRepository extends JpaRepository<TrainerEntity, Long> {

    @Query("""
            select new gym.dto.request.Credentials(u.username, u.password)
            from TrainerEntity t join t.user u
            where u.username = :username and u.isActive = true
            """)
    Optional<Credentials> findCredentials(String username);

    @Query("""
            select t from TrainerEntity t
            join fetch t.user u
            join fetch t.specialization
            where u.username = :username
            """)
    Optional<TrainerEntity> findByUsername(String username);

    @Query("""
            select t from TrainerEntity t
            join fetch t.user
            join fetch t.specialization
            where t.id in :ids
            """)
    List<TrainerEntity> findAllByIds(Set<Long> ids);
}
