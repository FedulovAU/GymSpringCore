package gym.service.exception;

public class AnalyticsUnavailableException extends RuntimeException {
    public AnalyticsUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
