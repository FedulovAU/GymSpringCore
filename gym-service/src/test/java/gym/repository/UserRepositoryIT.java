package gym.repository;

import gym.data.UserEntity;
import gym.enums.Role;
import gym.integration.RepositoryIT;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import static gym.repository.RepositoryITPreconditionsUtil.TRAINEE_JOHN_SMITH_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_ID;
import static gym.repository.RepositoryITPreconditionsUtil.UNKNOWN_USERNAME;
import static gym.repository.RepositoryITPreconditionsUtil.userJohnSmith;
import static gym.repository.RepositoryITPreconditionsUtil.userJohnSmithWithSuffix;
import static gym.repository.RepositoryITPreconditionsUtil.userKateGreen;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RepositoryIT
class UserRepositoryIT {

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
        persist(userJohnSmith());

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(userJohnSmith()));
    }

    @Test
    void findByUsername_existingUser_returnsUser() {
        var id = persist(userJohnSmith());

        var found = userRepository.findByUsername(TRAINEE_JOHN_SMITH_USERNAME).orElseThrow();

        assertEquals(id, found.getId());
        assertEquals("John", found.getFirstName());
        assertEquals("Smith", found.getLastName());
        assertEquals(Role.TRAINEE, found.getRole());
        assertTrue(found.isActive());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        persist(userJohnSmith());

        assertTrue(userRepository.findByUsername(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findFirstByBaseUsername_severalSuffixes_returnsHighestSuffix() {
        persist(userJohnSmithWithSuffix(2));
        persist(userJohnSmithWithSuffix(10));
        persist(userJohnSmith());

        var found = userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(TRAINEE_JOHN_SMITH_USERNAME)
                .orElseThrow();

        assertEquals(10, found.getUsernameSuffix());
    }

    @Test
    void findFirstByBaseUsername_unknownBaseUsername_returnsEmpty() {
        persist(userJohnSmith());

        assertTrue(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(UNKNOWN_USERNAME).isEmpty());
    }

    @Test
    void findLockedById_existingUser_returnsLockedUser() {
        var id = persist(userJohnSmith());
        var userKateGreenId = persist(userKateGreen());
        commitAndStartNewTransaction();

        var locked = userRepository.findLockedById(id).orElseThrow();

        assertEquals(id, locked.getId());
        assertTrue(isLockedForOthers(locked.getId()));
        assertFalse(isLockedForOthers(userKateGreenId));
    }

    @Test
    void findLockedById_unknownId_returnsEmpty() {
        assertTrue(userRepository.findLockedById(UNKNOWN_ID).isEmpty());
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
}
