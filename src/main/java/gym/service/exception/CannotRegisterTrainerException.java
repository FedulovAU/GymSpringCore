package gym.service.exception;

public class CannotRegisterTrainerException extends RuntimeException {
    public CannotRegisterTrainerException(String message, Throwable cause) {
        super(message, cause);
    }
}
