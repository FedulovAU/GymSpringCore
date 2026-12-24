package gym.repository;

import gym.data.AuthenticationStateEntity;
import gym.integration.RepositoryIT;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import static gym.repository.RepositoryITPreconditionsUtil.OTHER_USER_ID;
import static gym.repository.RepositoryITPreconditionsUtil.TOKEN_VERSION;
import static gym.repository.RepositoryITPreconditionsUtil.USER_ID;
import static gym.repository.RepositoryITPreconditionsUtil.authenticationState;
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
        authenticationStateRepository.saveAndFlush(authenticationState(USER_ID));
        entityManager.clear();

        var found = authenticationStateRepository.findByUserId(USER_ID).orElseThrow();

        assertEquals(USER_ID, found.getUserId());
        assertEquals(TOKEN_VERSION, found.getTokenVersion());
    }

    @Test
    void save_duplicateUserId_throws() {
        persist(authenticationState(USER_ID));

        assertThrows(DataIntegrityViolationException.class,
                () -> authenticationStateRepository.saveAndFlush(authenticationState(USER_ID)));
    }

    @Test
    void findByUserId_unknownUserId_returnsEmpty() {
        persist(authenticationState(USER_ID));

        assertTrue(authenticationStateRepository.findByUserId(OTHER_USER_ID).isEmpty());
    }

    @Test
    void existsByUserIdAndTokenVersion_sameVersion_returnsTrue() {
        persist(authenticationState(USER_ID));

        assertTrue(authenticationStateRepository.existsByUserIdAndTokenVersion(USER_ID, TOKEN_VERSION));
    }

    @Test
    void existsByUserIdAndTokenVersion_otherVersion_returnsFalse() {
        persist(authenticationState(USER_ID));

        assertFalse(authenticationStateRepository.existsByUserIdAndTokenVersion(USER_ID, TOKEN_VERSION + 1));
    }

    @Test
    void findLockedByUserId_existingState_returnsLockedState() {
        persist(authenticationState(USER_ID));
        persist(authenticationState(OTHER_USER_ID));
        commitAndStartNewTransaction();

        var locked = authenticationStateRepository.findLockedByUserId(USER_ID).orElseThrow();

        assertEquals(USER_ID, locked.getUserId());
        assertTrue(isLockedForOthers(USER_ID));
        assertFalse(isLockedForOthers(OTHER_USER_ID));
    }

    @Test
    void findLockedByUserId_unknownUserId_returnsEmpty() {
        assertTrue(authenticationStateRepository.findLockedByUserId(USER_ID).isEmpty());
    }

    @Test
    void deleteByUserId_existingState_deletesOnlyThatState() {
        persist(authenticationState(USER_ID));
        persist(authenticationState(OTHER_USER_ID));

        authenticationStateRepository.deleteByUserId(USER_ID);
        entityManager.flush();
        entityManager.clear();

        assertTrue(authenticationStateRepository.findByUserId(USER_ID).isEmpty());
        assertTrue(authenticationStateRepository.findByUserId(OTHER_USER_ID).isPresent());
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
