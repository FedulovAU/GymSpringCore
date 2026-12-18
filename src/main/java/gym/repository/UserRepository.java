package gym.repository;

import gym.data.UserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    @Transactional(readOnly = true)
    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findFirstByBaseUsernameOrderByUsernameSuffixDesc(String baseUsername);

    @Transactional(readOnly = true)
    @Query("""
            select count(u) > 0 from UserEntity u
            where u.id = :id and u.tokenVersion = :tokenVersion and u.isActive = true
            """)
    boolean existsActiveByIdAndTokenVersion(Long id, int tokenVersion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.id = :id")
    Optional<UserEntity> lockById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.username = :username")
    Optional<UserEntity> lockByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select u from UserEntity u
            where u.id = (select t.user.id from TraineeEntity t where t.id = :traineeId)
            """)
    Optional<UserEntity> lockByTraineeId(Long traineeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select u from UserEntity u
            where u.id = (select t.user.id from TrainerEntity t where t.id = :trainerId)
            """)
    Optional<UserEntity> lockByTrainerId(Long trainerId);
}
