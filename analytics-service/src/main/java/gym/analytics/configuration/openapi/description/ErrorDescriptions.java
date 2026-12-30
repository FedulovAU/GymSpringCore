package gym.analytics.configuration.openapi.description;

public final class ErrorDescriptions {
    public static final String BAD_REQUEST = "The request is malformed or fails validation.";
    public static final String UNAUTHORIZED = "The token is missing, invalid or expired.";
    public static final String FORBIDDEN_ROLE = "The token has the wrong role.";
    public static final String SUMMARY_NOT_FOUND = "No summary is recorded for the trainer.";

    private ErrorDescriptions() {
    }
}
