package gym.repository;

import gym.data.UserEntity;
import gym.enums.Role;
import gym.integration.RepositoryIT;
import gym.integration.TestEntities;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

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
    private final PlatformTransactionManager transactionManager;

    UserRepositoryIT(
            UserRepository userRepository,
            TestEntityManager entityManager,
            PlatformTransactionManager transactionManager) {
        this.userRepository = userRepository;
        this.entityManager = entityManager;
        this.transactionManager = transactionManager;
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
    void existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue_activeUserWithSameVersion_returnsTrue() {
        var id = persist(user());

        assertTrue(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(id, 0));
    }

    @Test
    void existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue_otherVersion_returnsFalse() {
        var id = persist(user());

        assertFalse(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(id, 1));
    }

    @Test
    void existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue_inactiveUser_returnsFalse() {
        var user = user();
        user.setActive(false);
        var id = persist(user);

        assertFalse(userRepository.existsByIdAndAuthenticationStateTokenVersionAndIsActiveTrue(id, 0));
    }

    @Test
    void findLockedById_existingUser_returnsLockedUser() {
        var id = persist(user());
        var otherUserId = persist(TestEntities.user("Kate", "Green", Role.TRAINEE));
        commitAndStartNewTransaction();

        var locked = userRepository.findLockedById(id).orElseThrow();

        assertEquals(id, locked.getId());
        assertTrue(isLockedForOthers(locked.getId()));
        assertFalse(isLockedForOthers(otherUserId));
    }

    @Test
    void findLockedById_unknownId_returnsEmpty() {
        assertTrue(userRepository.findLockedById(UNKNOWN_ID).isEmpty());
    }

    @Test
    void findLockedByUsername_existingUser_returnsLockedUser() {
        var id = persist(user());
        var otherUserId = persist(TestEntities.user("Kate", "Green", Role.TRAINEE));
        commitAndStartNewTransaction();

        var locked = userRepository.findLockedByUsername(USERNAME).orElseThrow();

        assertEquals(id, locked.getId());
        assertTrue(isLockedForOthers(locked.getId()));
        assertFalse(isLockedForOthers(otherUserId));
    }

    @Test
    void findLockedByUsername_unknownUsername_returnsEmpty() {
        assertTrue(userRepository.findLockedByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    private Long persist(UserEntity user) {
        var id = entityManager.persistAndFlush(user).getId();
        entityManager.clear();
        return id;
    }

    private static void commitAndStartNewTransaction() {
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TestTransaction.start();
    }

    private boolean isLockedForOthers(Long id) {
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return transaction.execute(status -> entityManager.getEntityManager()
                .createNativeQuery("select id from users where id = :id for update skip locked")
                .setParameter("id", id)
                .getResultList()
                .isEmpty());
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
