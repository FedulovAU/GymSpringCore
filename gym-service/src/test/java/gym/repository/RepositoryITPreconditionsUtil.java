package gym.repository;

import gym.data.AuthenticationStateEntity;
import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.UserEntity;
import gym.enums.Role;
import gym.integration.TestEntities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

final class RepositoryITPreconditionsUtil {

    static final Long USER_ID = 10L;
    static final Long OTHER_USER_ID = 11L;
    static final Long UNKNOWN_ID = 999L;
    static final int TOKEN_VERSION = 4;

    static final String TRAINEE_JOHN_SMITH_USERNAME = "John_Smith";
    static final String TRAINER_ANNA_LEE_USERNAME = "Anna_Lee";
    static final String UNKNOWN_USERNAME = "Leo_Stone";

    static final LocalDate FROM = LocalDate.of(2030, 1, 10);
    static final LocalDate TO = LocalDate.of(2030, 1, 11);
    static final LocalDateTime BEFORE_PERIOD = LocalDateTime.of(2030, 1, 9, 23, 59);
    static final LocalDateTime PERIOD_START = LocalDateTime.of(2030, 1, 10, 0, 0);
    static final LocalDateTime PERIOD_END = LocalDateTime.of(2030, 1, 11, 23, 59);
    static final LocalDateTime AFTER_PERIOD = LocalDateTime.of(2030, 1, 12, 0, 0);
    static final LocalDateTime TRAINING_DATE = LocalDateTime.of(2030, 1, 10, 9, 0);

    static final Set<String> TABLES =
            Set.of(
                    "users",
                    "authentication_state",
                    "training_type",
                    "trainee",
                    "trainer",
                    "assigned_trainers",
                    "training");

    private RepositoryITPreconditionsUtil() {
    }

    static AuthenticationStateEntity authenticationState(Long userId) {
        return TestEntities.authenticationState(userId, TOKEN_VERSION);
    }

    static UserEntity userJohnSmith() {
        return TestEntities.user("John", "Smith", Role.TRAINEE);
    }

    static UserEntity userJohnSmithWithSuffix(int suffix) {
        var user = userJohnSmith();
        user.setUsername(TRAINEE_JOHN_SMITH_USERNAME + "_" + suffix);
        user.setUsernameSuffix(suffix);
        return user;
    }

    static UserEntity userKateGreen() {
        return TestEntities.user("Kate", "Green", Role.TRAINEE);
    }

    static TraineeEntity traineeJohnSmith() {
        return TestEntities.trainee("John", "Smith");
    }

    static TraineeEntity traineeMiaWong() {
        return TestEntities.trainee("Mia", "Wong");
    }

    static TrainerEntity trainerAnnaLee() {
        return TestEntities.trainer("Anna", "Lee", TestEntities.crossfit());
    }

    static TrainerEntity trainerMarkBrown() {
        return TestEntities.trainer("Mark", "Brown", TestEntities.fitness());
    }

    static TrainerEntity trainerSaraConnor() {
        return TestEntities.trainer("Sara", "Connor", TestEntities.crossfit());
    }
}
