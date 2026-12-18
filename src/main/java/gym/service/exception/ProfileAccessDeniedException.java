package gym.service.exception;

import org.springframework.security.access.AccessDeniedException;

public class ProfileAccessDeniedException extends AccessDeniedException {
    public ProfileAccessDeniedException(String message) {
        super(message);
    }
}
