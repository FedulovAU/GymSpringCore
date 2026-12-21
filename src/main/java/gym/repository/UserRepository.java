package gym.repository;

import gym.data.UserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    @Transactional(readOnly = true)
    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findFirstByBaseUsernameOrderByUsernameSuffixDesc(String baseUsername);

    @Transactional(readOnly = true)
    boolean existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(Long id, int tokenVersion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findLockedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findLockedByUsername(String username);
}
