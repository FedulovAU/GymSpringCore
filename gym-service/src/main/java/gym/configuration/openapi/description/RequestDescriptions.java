package gym.configuration.openapi.description;

public final class RequestDescriptions {
    public static final String FIRST_NAME = "User's first name. Letters only.";
    public static final String LAST_NAME = "User's last name. Letters only.";
    public static final String FIRST_OR_LAST_NAME = "User's first or last name. Letters only.";
    public static final String USERNAME = "String in a format '{firstname}_{lastname}_{postfix}', " +
            "where '_{postfix}' is optional, and postfix is positive integer.";
    public static final String ADDRESS = "User's residential address. Not blank when present.";
    public static final String FROM_DATE = "Training start date in ISO-8601 format (YYYY-MM-DD). " +
            "Inclusive. Must not be after `toDate`.";
    public static final String TO_DATE = "Training end date in ISO-8601 format (YYYY-MM-DD).";
    public static final String PASSWORD = "Must be no less than 10 characters, contain at least one uppercase letter," +
            " one lowercase letter, one digit and one special character.";

    private RequestDescriptions() {
    }
}
