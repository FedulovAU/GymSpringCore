package gym.analytics.configuration.openapi.description;

public final class OperationDescriptions {
    public static final String RECORD_TRAINING = """
            Adds one training to the trainer's monthly total, or subtracts it when `actionType` is `DELETE`.""";

    public static final String RECORD_TRAININGS = """
            Applies several trainings to their trainers' monthly totals in one call.""";

    private OperationDescriptions() {
    }
}
