package gym.service.exception;

public class EmbeddedServerException extends RuntimeException {
    public EmbeddedServerException(String message, Throwable cause) {
        super(message, cause);
    }
}
