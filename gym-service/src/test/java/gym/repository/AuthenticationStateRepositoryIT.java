package gym.repository;

import gym.data.AuthenticationStateEntity;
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
class AuthenticationStateRepositoryIT {

    private final AuthenticationStateRepository authenticationStateRepository;
    private final TestEntityManager entityManager;
    private final PlatformTransactionManager transactionManager;

    AuthenticationStateRepositoryIT(
            AuthenticationStateRepository authenticationStateRepository,
            TestEntityManager entityManager,
            PlatformTransactionManager transactionManager) {
        this.authenticationStateRepository = authenticationStateRepository;
        this.entityManager = entityManager;
        this.transactionManager = transactionManager;
    }

    @Test
    void save_userIdWithoutUser_savesState() {
        var userId = 10L;
        var tokenVersion = 4;

        authenticationStateRepository.saveAndFlush(
                RepositoryITUtil.buildAuthenticationStateEntity(userId, tokenVersion));
        entityManager.clear();

        var found = authenticationStateRepository.findByUserId(userId).orElseThrow();

        assertEquals(userId, found.getUserId());
        assertEquals(tokenVersion, found.getTokenVersion());
    }

    @Test
    void save_duplicateUserId_throws() {
        var userId = 10L;
        persist(RepositoryITUtil.buildAuthenticationStateEntity(userId, 4));

        assertThrows(DataIntegrityViolationException.class,
                () -> authenticationStateRepository.saveAndFlush(
                        RepositoryITUtil.buildAuthenticationStateEntity(userId, 4)));
    }

    @Test
    void findByUserId_unknownUserId_returnsEmpty() {
        persist(RepositoryITUtil.buildAuthenticationStateEntity(10L, 4));

        assertTrue(authenticationStateRepository.findByUserId(11L).isEmpty());
    }

    @Test
    void existsByUserIdAndTokenVersion_sameVersion_returnsTrue() {
        var userId = 10L;
        var tokenVersion = 4;
        persist(RepositoryITUtil.buildAuthenticationStateEntity(userId, tokenVersion));

        assertTrue(authenticationStateRepository.existsByUserIdAndTokenVersion(userId, tokenVersion));
    }

    @Test
    void existsByUserIdAndTokenVersion_otherVersion_returnsFalse() {
        var userId = 10L;
        var tokenVersion = 4;
        persist(RepositoryITUtil.buildAuthenticationStateEntity(userId, tokenVersion));

        assertFalse(authenticationStateRepository.existsByUserIdAndTokenVersion(userId, tokenVersion + 1));
    }

    @Test
    void findLockedByUserId_existingState_returnsLockedState() {
        var userId = 10L;
        var otherUserId = 11L;
        persist(RepositoryITUtil.buildAuthenticationStateEntity(userId, 4));
        persist(RepositoryITUtil.buildAuthenticationStateEntity(otherUserId, 4));
        commitAndStartNewTransaction();

        var locked = authenticationStateRepository.findLockedByUserId(userId).orElseThrow();

        assertEquals(userId, locked.getUserId());
        assertTrue(isLockedForOthers(userId));
        assertFalse(isLockedForOthers(otherUserId));
    }

    @Test
    void findLockedByUserId_unknownUserId_returnsEmpty() {
        assertTrue(authenticationStateRepository.findLockedByUserId(10L).isEmpty());
    }

    @Test
    void deleteByUserId_existingState_deletesOnlyThatState() {
        var userId = 10L;
        var otherUserId = 11L;
        persist(RepositoryITUtil.buildAuthenticationStateEntity(userId, 4));
        persist(RepositoryITUtil.buildAuthenticationStateEntity(otherUserId, 4));

        authenticationStateRepository.deleteByUserId(userId);
        entityManager.flush();
        entityManager.clear();

        assertTrue(authenticationStateRepository.findByUserId(userId).isEmpty());
        assertTrue(authenticationStateRepository.findByUserId(otherUserId).isPresent());
    }

    private void persist(AuthenticationStateEntity state) {
        entityManager.persistAndFlush(state);
        entityManager.clear();
    }

    private static void commitAndStartNewTransaction() {
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TestTransaction.start();
    }

    private boolean isLockedForOthers(Long userId) {
        var query = "select id from authentication_state where user_id = :userId for update skip locked";
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return transaction.execute(status -> entityManager.getEntityManager()
                .createNativeQuery(query)
                .setParameter("userId", userId)
                .getResultList()
                .isEmpty());
    }
}
