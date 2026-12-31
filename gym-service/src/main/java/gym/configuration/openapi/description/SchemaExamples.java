package gym.configuration.openapi.description;

public final class SchemaExamples {
    public static final String TRAINEE = """
            {"id": 1, "username": "John_Smith", "firstName": "John", "lastName": "Smith",
             "dateOfBirth": "1990-05-17", "address": "12 Oak St", "trainers": null}""";
    public static final String TRAINER = """
            {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
             "specialization": "CROSSFIT", "trainees": null}""";
    public static final String TRAINEES = "[" + TRAINEE + "]";
    public static final String TRAINERS = "[" + TRAINER + "]";

    private SchemaExamples() {
    }
}
