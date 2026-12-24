package gym.service.exception;

public class NotProfileOwnerException extends RuntimeException {
    public NotProfileOwnerException(String message) {
        super(message);
    }
}
