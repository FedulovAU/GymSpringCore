package gym.analytics.configuration.openapi.description;

public final class SchemaExamples {
    public static final String TRAINING_EVENT = """
            {"trainerUsername": "Anna_Lee", "trainerFirstName": "Anna", "trainerLastName": "Lee",
             "isActive": true, "trainingDate": "2030-01-15T18:00:00", "trainingDurationMinutes": 45,
             "actionType": "ADD"}""";
    public static final String TRAINING_EVENTS = "[" + TRAINING_EVENT + "]";

    private SchemaExamples() {
    }
}
