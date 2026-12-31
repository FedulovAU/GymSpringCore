package gym.service.mapper;

import gym.data.AuthenticationStateEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AuthenticationStateMapper {
    public AuthenticationStateEntity toState(Long userId) {
        var state = new AuthenticationStateEntity();
        state.setUserId(userId);
        return state;
    }

    public AuthenticationStateEntity toStateWithTokenVersion(AuthenticationStateEntity state, int tokenVersion) {
        var updatedState = copyState(state);
        updatedState.setTokenVersion(tokenVersion);
        return updatedState;
    }

    public AuthenticationStateEntity toStateWithFailedAttempts(
            AuthenticationStateEntity state,
            int failedAttempts,
            Instant lastFailedAt) {
        var updatedState = copyState(state);
        updatedState.setFailedAttempts(failedAttempts);
        updatedState.setLastFailedAt(lastFailedAt);
        updatedState.setLockedUntil(null);
        return updatedState;
    }

    public AuthenticationStateEntity toStateWithoutFailedAttempts(AuthenticationStateEntity state) {
        return toStateWithFailedAttempts(state, 0, null);
    }

    public AuthenticationStateEntity toLockedState(
            AuthenticationStateEntity state,
            Instant lastFailedAt,
            Instant lockedUntil,
            int tokenVersion) {
        var updatedState = toStateWithTokenVersion(state, tokenVersion);
        updatedState.setFailedAttempts(0);
        updatedState.setLastFailedAt(lastFailedAt);
        updatedState.setLockedUntil(lockedUntil);
        return updatedState;
    }

    private AuthenticationStateEntity copyState(AuthenticationStateEntity state) {
        var copy = toState(state.getUserId());
        copy.setId(state.getId());
        copy.setTokenVersion(state.getTokenVersion());
        copy.setFailedAttempts(state.getFailedAttempts());
        copy.setLastFailedAt(state.getLastFailedAt());
        copy.setLockedUntil(state.getLockedUntil());
        return copy;
    }
}
