package gym.configuration.openapi.description;

public final class ResponseDescriptions {
    public static final String USERNAME =
            "Unique username, built from the first and last name, with a numeric suffix if it was taken.";
    public static final String FIRST_NAME = "User's first name.";
    public static final String LAST_NAME = "User's last name.";

    private ResponseDescriptions() {
    }
}
