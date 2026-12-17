package gym.security;

import gym.enums.Role;
import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

@Getter
public class GymUserDetails extends User {
    private final Long userId;
    private final Role role;
    private final int tokenVersion;

    public GymUserDetails(
            Long userId,
            String username,
            String password,
            Role role,
            int tokenVersion,
            boolean isActive,
            boolean isLocked) {
        super(
                username,
                password,
                isActive,
                true,
                true,
                !isLocked,
                AuthorityUtils.createAuthorityList("ROLE_" + role.name()));
        this.userId = userId;
        this.role = role;
        this.tokenVersion = tokenVersion;
    }
}
