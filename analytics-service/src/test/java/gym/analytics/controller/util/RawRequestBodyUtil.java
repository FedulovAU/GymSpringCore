package gym.analytics.controller.util;

import java.util.List;

public final class RawRequestBodyUtil {
    private RawRequestBodyUtil() {
    }

    public static List<String> buildInvalidTrainingEvents() {
        return List.of(
                """
                {
                    "trainerUsername": "",
                    "trainerFirstName": "Anna",
                    "trainerLastName": "Lee",
                    "isActive": true,
                    "trainingDate": "2030-01-15T18:00:00",
                    "trainingDurationMinutes": 45,
                    "actionType": "ADD"
                }
                """,
                """
                {
                    "trainerUsername": "Anna_Lee",
                    "trainerFirstName": "Anna",
                    "trainerLastName": "Lee",
                    "trainingDate": "2030-01-15T18:00:00",
                    "trainingDurationMinutes": 45,
                    "actionType": "ADD"
                }
                """,
                """
                {
                    "trainerUsername": "Anna_Lee",
                    "trainerFirstName": "Anna",
                    "trainerLastName": "Lee",
                    "isActive": true,
                    "trainingDate": "2030-01-15T18:00:00",
                    "trainingDurationMinutes": 45,
                    "actionType": "ARCHIVE"
                }
                """
        );
    }

    public static List<String> buildInvalidTrainingEventBatches() {
        return List.of(
                """
                {
                    "trainings": []
                }
                """,
                """
                {
                }
                """,
                """
                {
                    "trainings": [
                        {
                            "trainerUsername": "",
                            "trainerFirstName": "Anna",
                            "trainerLastName": "Lee",
                            "isActive": true,
                            "trainingDate": "2030-01-15T18:00:00",
                            "trainingDurationMinutes": 45,
                            "actionType": "DELETE"
                        }
                    ]
                }
                """
        );
    }
}
