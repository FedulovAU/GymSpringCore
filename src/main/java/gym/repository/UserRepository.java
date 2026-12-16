package gym.repository;

import gym.data.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    @Transactional(readOnly = true)
    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findFirstByBaseUsernameOrderByUsernameSuffixDesc(String baseUsername);
}
