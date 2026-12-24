package gym.service.mapper;

import gym.data.AuthenticationStateEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationStateMapperTest {

    private static final Long ID = 20L;
    private static final Long USER_ID = 10L;
    private static final Instant FAILED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant LOCKED_UNTIL = Instant.parse("2026-12-01T10:05:00Z");

    private AuthenticationStateMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new AuthenticationStateMapper();
    }

    @Test
    void toStateWithTokenVersion_copiesStateWithNewVersionAndLeavesOriginalUntouched() {
        var state = state();

        var result = mapper.toStateWithTokenVersion(state, 5);

        var expected = state();
        expected.setTokenVersion(5);
        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
        assertThat(state).usingRecursiveComparison().isEqualTo(state());
    }

    @Test
    void toStateWithoutFailedAttempts_clearsFailuresAndKeepsVersion() {
        var state = state();
        state.setLockedUntil(LOCKED_UNTIL);

        var result = mapper.toStateWithoutFailedAttempts(state);

        var expected = state();
        expected.setFailedAttempts(0);
        expected.setLastFailedAt(null);
        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toLockedState_copiesStateWithLockAndLeavesOriginalUntouched() {
        var state = state();

        var result = mapper.toLockedState(state, FAILED_AT, LOCKED_UNTIL, 5);

        var expected = state();
        expected.setTokenVersion(5);
        expected.setFailedAttempts(0);
        expected.setLockedUntil(LOCKED_UNTIL);
        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
        assertThat(state).usingRecursiveComparison().isEqualTo(state());
    }

    private static AuthenticationStateEntity state() {
        var state = new AuthenticationStateEntity();
        state.setId(ID);
        state.setUserId(USER_ID);
        state.setTokenVersion(4);
        state.setFailedAttempts(2);
        state.setLastFailedAt(FAILED_AT);
        return state;
    }
}
