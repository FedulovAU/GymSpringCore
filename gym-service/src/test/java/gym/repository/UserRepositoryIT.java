package gym.repository;

import gym.data.UserEntity;
import gym.enums.Role;
import gym.integration.RepositoryIT;
import gym.repository.util.RepositoryITUtil;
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
        persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE));

        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE)));
    }

    @Test
    void findByUsername_existingUser_returnsUser() {
        var id = persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE));

        var found = userRepository.findByUsername("John_Smith").orElseThrow();

        assertEquals(id, found.getId());
        assertEquals("John", found.getFirstName());
        assertEquals("Smith", found.getLastName());
        assertEquals(Role.TRAINEE, found.getRole());
        assertTrue(found.isActive());
    }

    @Test
    void findByUsername_unknownUsername_returnsEmpty() {
        persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE));

        assertTrue(userRepository.findByUsername("Leo_Stone").isEmpty());
    }

    @Test
    void findFirstByBaseUsername_severalSuffixes_returnsHighestSuffix() {
        persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE, 2));
        persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE, 10));
        persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE));

        var found = userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc("John_Smith").orElseThrow();

        assertEquals(10, found.getUsernameSuffix());
    }

    @Test
    void findFirstByBaseUsername_unknownBaseUsername_returnsEmpty() {
        persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE));

        assertTrue(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc("Leo_Stone").isEmpty());
    }

    @Test
    void findLockedById_existingUser_returnsLockedUser() {
        var id = persist(RepositoryITUtil.buildUserEntity("John_Smith", Role.TRAINEE));
        var kateGreenId = persist(RepositoryITUtil.buildUserEntity("Kate_Green", Role.TRAINEE));
        commitAndStartNewTransaction();

        var locked = userRepository.findLockedById(id).orElseThrow();

        assertEquals(id, locked.getId());
        assertTrue(isLockedForOthers(locked.getId()));
        assertFalse(isLockedForOthers(kateGreenId));
    }

    @Test
    void findLockedById_unknownId_returnsEmpty() {
        assertTrue(userRepository.findLockedById(999L).isEmpty());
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
