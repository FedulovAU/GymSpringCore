package gym.controller.util;

import java.util.List;

public class RawRequestBodyUtil {
    private RawRequestBodyUtil() {
    }

    public static List<String> buildInvalidUpdateTraineeRequests() {
        return List.of(
                """
                {
                    "firstName": "",
                    "lastName": "Smith",
                    "dateOfBirth": "1990-01-01",
                }
                """,
                """
                {
                    "firstName": "John",
                    "dateOfBirth": "1990-01-01",
                }
                """,
                """
                {
                    "firstName": "John",
                    "lastName": "Smith",
                    "dateOfBirth": "not_a_date",
                }
                """,
                """
                {
                    "dateOfBirth": "1990-01-01",
                }
                """
        );
    }

    public static List<String> buildInvalidTraineeTrainingFilters(){
        return List.of(
            """
            {
                "fromDate": "2026-12-01",
                "toDate": "2026-12-02",
            }
            """,
            """
            {
                "traineeUsername": "John_Smith",
                "fromDate": "not_a_date",
                "toDate": "2026-12-31",
            }
            """,
            """
            {
                "traineeUsername": "John_Smith",
                "fromDate": "2026-12-02",
                "toDate": "2026-12-01",
            }
            """,
            """
            {
                "traineeUsername": "John_Smith",
                trainerName: "not_a_trainer_name_123",
            }
            """
        );
    }

    public static List<String> buildInvalidUpdateTrainerRequests() {
        return List.of(
                """
                {
                    "firstName": "",
                    "lastName": "Lee",
                    "specialization": "CROSSFIT"
                }
                """,
                """
                {
                    "firstName": "Anna",
                    "specialization": "CROSSFIT"
                }
                """,
                """
                {
                    "firstName": "Anna",
                    "lastName": "Lee",
                    "specialization": "YOGA"
                }
                """,
                """
                {
                    "specialization": "CROSSFIT"
                }
                """
        );
    }

    public static List<String> buildInvalidTrainerTrainingFilters(){
        return List.of(
            """
            {
                "fromDate": "2026-12-01",
                "toDate": "2026-12-02"
            }
            """,
            """
            {
                "trainerUsername": "Anna_Lee",
                "fromDate": "not_a_date",
                "toDate": "2026-12-31"
            }
            """,
            """
            {
                "trainerUsername": "Anna_Lee",
                "fromDate": "2026-12-02",
                "toDate": "2026-12-01"
            }
            """,
            """
            {
                "trainerUsername": "Anna_Lee",
                "traineeName": "not_a_trainee_name_123"
            }
            """
        );
    }

    public static List<String> buildInvalidCredentials(){
        return List.of(
                """
                {
                    "username": "",
                    "password": "Secret123!"
                }
                """,
                """
                {
                    "password": "Secret123!"
                }
                """,
                """
                {
                    "username": "Anna_Lee",
                    "password": ""
                }
                """,
                """
                {
                    "username": "Anna_Lee"
                }
                """
        );
    }
}
