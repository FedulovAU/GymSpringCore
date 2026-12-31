package gym.service.exception;

public class CannotRegisterTraineeException extends RuntimeException {
    public CannotRegisterTraineeException(String message, Throwable cause) {
        super(message, cause);
    }
}
