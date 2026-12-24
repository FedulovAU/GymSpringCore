package gym.repository;

import gym.data.AuthenticationStateEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface AuthenticationStateRepository extends JpaRepository<AuthenticationStateEntity, Long> {

    Optional<AuthenticationStateEntity> findByUserId(Long userId);

    boolean existsByUserIdAndTokenVersion(Long userId, int tokenVersion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthenticationStateEntity> findLockedByUserId(Long userId);

    void deleteByUserId(Long userId);
}
