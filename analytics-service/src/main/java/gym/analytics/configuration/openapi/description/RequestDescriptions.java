package gym.analytics.configuration.openapi.description;

public final class RequestDescriptions {
    public static final String TRAINING_DATE = "Training start date and time in ISO-8601 format " +
            "(YYYY-MM-DDTHH:mm:ss). Its year and month decide which monthly total the duration lands in.";
    public static final String ACTION_TYPE = "`ADD` adds the duration to the trainer's monthly total, " +
            "`DELETE` subtracts it. A `DELETE` for a trainer with no recorded summary is rejected.";

    private RequestDescriptions() {
    }
}
