package gym.repository;

import gym.data.UserEntity;
import gym.enums.Role;
import gym.integration.RepositoryIT;
import gym.integration.TestEntities;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class UserRepositoryIT {

    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Smith";
    private static final String USERNAME = "John_Smith";
    private static final String UNKNOWN_USERNAME = "Mia_Wong";
    private static final Long UNKNOWN_ID = 999L;

    private final UserRepository userRepository;
    private final TestEntityManager entityManager;

    UserRepositoryIT(UserRepository userRepository, TestEntityManager entityManager) {
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Test
    void save_duplicateUsername_throws() {
        persist(user());

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(user()));
    }

    @Test
    void findByUsername_existingUser_returnsUser() {
        var id = persist(user());

        var found = userRepository.findByUsername(USERNAME).orElseThrow();

        assertEquals(id, found.getId());
        assertEquals(FIRST_NAME, found.getFirstName());
        assertEquals(LAST_NAME, found.getLastName());
        assertEquals(Role.TRAINEE, found.getRole());
        assertTrue(found.isActive());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        persist(user());

        assertTrue(userRepository.findByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findFirstByBaseUsername_severalSuffixes_returnsHighestSuffix() {
        persist(userWithSuffix(2));
        persist(userWithSuffix(10));
        persist(user());

        var found = userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(USERNAME).orElseThrow();

        assertEquals(10, found.getUsernameSuffix());
    }

    @Test
    void findFirstByBaseUsername_unknownBaseUsername_returnsEmpty() {
        persist(user());

        assertTrue(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void existsActiveByIdAndTokenVersion_activeUserWithSameVersion_returnsTrue() {
        var id = persist(user());

        assertTrue(userRepository.existsActiveByIdAndTokenVersion(id, 0));
    }

    @Test
    void existsActiveByIdAndTokenVersion_otherVersion_returnsFalse() {
        var id = persist(user());

        assertFalse(userRepository.existsActiveByIdAndTokenVersion(id, 1));
    }

    @Test
    void existsActiveByIdAndTokenVersion_inactiveUser_returnsFalse() {
        var user = user();
        user.setActive(false);
        var id = persist(user);

        assertFalse(userRepository.existsActiveByIdAndTokenVersion(id, 0));
    }

    @Test
    void lockById_existingUser_returnsLockedUser() {
        var id = persist(user());

        var locked = userRepository.lockById(id).orElseThrow();

        assertEquals(id, locked.getId());
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lockMode(locked));
    }

    @Test
    void lockById_unknownId_returnsEmpty() {
        assertTrue(userRepository.lockById(UNKNOWN_ID).isEmpty());
    }

    @Test
    void lockByUsername_existingUser_returnsLockedUser() {
        var id = persist(user());

        var locked = userRepository.lockByUsername(USERNAME).orElseThrow();

        assertEquals(id, locked.getId());
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lockMode(locked));
    }

    @Test
    void lockByUsername_unknownUsername_returnsEmpty() {
        assertTrue(userRepository.lockByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void lockByTraineeId_existingTrainee_returnsLockedUserOfTrainee() {
        persist(TestEntities.user("Kate", "Green", Role.TRAINEE));
        var trainee = entityManager.persistAndFlush(TestEntities.trainee(FIRST_NAME, LAST_NAME));
        entityManager.clear();

        var locked = userRepository.lockByTraineeId(trainee.getId()).orElseThrow();

        assertEquals(trainee.getUser().getId(), locked.getId());
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lockMode(locked));
    }

    @Test
    void lockByTraineeId_unknownId_returnsEmpty() {
        assertTrue(userRepository.lockByTraineeId(UNKNOWN_ID).isEmpty());
    }

    @Test
    void lockByTrainerId_existingTrainer_returnsLockedUserOfTrainer() {
        persist(TestEntities.user("Kate", "Green", Role.TRAINEE));
        var crossfit = TestEntities.crossfit();
        var trainer = entityManager.persistAndFlush(TestEntities.trainer(FIRST_NAME, LAST_NAME, crossfit));
        entityManager.clear();

        var locked = userRepository.lockByTrainerId(trainer.getId()).orElseThrow();

        assertEquals(trainer.getUser().getId(), locked.getId());
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lockMode(locked));
    }

    @Test
    void lockByTrainerId_unknownId_returnsEmpty() {
        assertTrue(userRepository.lockByTrainerId(UNKNOWN_ID).isEmpty());
    }

    private Long persist(UserEntity user) {
        var id = entityManager.persistAndFlush(user).getId();
        entityManager.clear();
        return id;
    }

    private LockModeType lockMode(UserEntity user) {
        return entityManager.getEntityManager().getLockMode(user);
    }

    private static UserEntity user() {
        return TestEntities.user(FIRST_NAME, LAST_NAME, Role.TRAINEE);
    }

    private static UserEntity userWithSuffix(int suffix) {
        var user = user();
        user.setUsername(USERNAME + "_" + suffix);
        user.setUsernameSuffix(suffix);
        return user;
    }
}
