package gym.configuration.openapi.description;

public final class ErrorDescriptions {
    public static final String BAD_REQUEST = "The request is malformed or fails validation.";
    public static final String UNAUTHORIZED = "The token is missing, invalid, expired or revoked.";
    public static final String FORBIDDEN_ROLE = "The token has the wrong role.";
    public static final String FORBIDDEN_OWNER =
            "The token has the wrong role, or belongs to another profile.";
    public static final String REGISTRATION_CONFLICT =
            "Simultaneous registrations with the same name. Try again.";
    public static final String TRAINEE_NOT_FOUND = "The trainee does not exist.";
    public static final String BAD_REQUEST_OR_PASSWORD =
            "The request is malformed or fails validation, or the current password is incorrect.";
    public static final String TRAINER_NOT_FOUND = "The trainer does not exist.";
    public static final String TRAINING_CONFLICT = """
            The trainee or trainer is inactive, the trainer is not assigned to the trainee,
            or either of them already has a training at an overlapping time.""";

    private ErrorDescriptions() {
    }
}
