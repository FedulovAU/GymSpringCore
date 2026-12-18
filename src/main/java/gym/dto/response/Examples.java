package gym.dto.response;

final class Examples {
    static final String TRAINEE = """
            {"id": 1, "username": "John_Smith", "firstName": "John", "lastName": "Smith",
             "dateOfBirth": "1990-05-17", "address": "12 Oak St", "trainers": null}""";
    static final String TRAINER = """
            {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
             "specialization": "CROSSFIT", "trainees": null}""";
    static final String TRAINEES = "[" + TRAINEE + "]";
    static final String TRAINERS = "[" + TRAINER + "]";

    private Examples() {
    }
}
