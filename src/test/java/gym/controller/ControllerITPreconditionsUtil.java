package gym.controller;

import gym.data.AuthenticationStateEntity;
import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.AddTraining;
import gym.dto.request.Credentials;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.enums.TrainingType;
import gym.integration.TestEntities;
import gym.integration.TestProblems;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

final class ControllerITPreconditionsUtil {

    static final Long TRAINEE_JOHN_SMITH_ID = 1L;
    static final Long TRAINEE_JOHN_SMITH_USER_ID = 10L;
    static final Long TRAINEE_MIA_WONG_ID = 2L;
    static final Long TRAINEE_MIA_WONG_USER_ID = 11L;
    static final Long TRAINER_ANNA_LEE_ID = 3L;
    static final Long TRAINER_ANNA_LEE_USER_ID = 12L;
    static final Long TRAINER_MARK_BROWN_ID = 4L;
    static final Long TRAINER_MARK_BROWN_USER_ID = 13L;
    static final Long TRAINING_ID = 5L;
    static final Long NEW_ID = 6L;
    static final Long NEW_USER_ID = 14L;
    static final Long UNKNOWN_ID = 999L;

    static final String TRAINEE_JOHN_SMITH_USERNAME = "John_Smith";
    static final String TRAINEE_MIA_WONG_USERNAME = "Mia_Wong";
    static final String TRAINER_ANNA_LEE_USERNAME = "Anna_Lee";
    static final String UNKNOWN_USERNAME = "Kate_Green";

    static final String NEW_PASSWORD = "NewSecret12345!";
    static final String WRONG_PASSWORD = "Wrong12345!";
    static final String NEW_ADDRESS = "45 Elm Rd";
    static final LocalDate NEW_BIRTH_DATE = LocalDate.of(1988, 11, 3);

    static final String TRAINING_NAME = "Morning WOD";
    static final LocalDateTime TRAINING_DATE = LocalDate.now().plusDays(7).atTime(9, 0);

    static final String LOGIN_URI = "/auth/login";
    static final String LOGOUT_URI = "/auth/logout";
    static final int TOKEN_VERSION = 4;
    static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    static final Credentials CREDENTIALS = new Credentials(TRAINEE_JOHN_SMITH_USERNAME, TestEntities.PASSWORD);
    static final Credentials WRONG_CREDENTIALS = new Credentials(TRAINEE_JOHN_SMITH_USERNAME, WRONG_PASSWORD);
    static final AddTraining ADD_TRAINING = new AddTraining(
            TRAINEE_JOHN_SMITH_ID, TRAINER_ANNA_LEE_ID, TRAINING_NAME, TRAINING_DATE, TestEntities.DURATION_MINUTES);

    static final Trainee TRAINEE_JOHN_SMITH = new Trainee(
            TRAINEE_JOHN_SMITH_ID,
            TRAINEE_JOHN_SMITH_USERNAME,
            "John",
            "Smith",
            TestEntities.BIRTH_DATE,
            TestEntities.ADDRESS,
            null);
    static final Trainer TRAINER_ANNA_LEE =
            new Trainer(TRAINER_ANNA_LEE_ID, TRAINER_ANNA_LEE_USERNAME, "Anna", "Lee", TrainingType.CROSSFIT, null);
    static final Trainer TRAINER_MARK_BROWN =
            new Trainer(TRAINER_MARK_BROWN_ID, "Mark_Brown", "Mark", "Brown", TrainingType.FITNESS, null);
    static final ProblemDetail AUTHENTICATION_FAILED = TestProblems.problem(
            HttpStatus.UNAUTHORIZED,
            "authentication-failed",
            "Authentication Failed",
            "Username or password is wrong, or the account is inactive.",
            LOGIN_URI);

    private ControllerITPreconditionsUtil() {
    }

    static AuthenticationStateEntity authenticationState(Long userId) {
        return TestEntities.authenticationState(userId, TOKEN_VERSION);
    }

    static TraineeEntity traineeJohnSmith() {
        return TestEntities.traineeWithId(TRAINEE_JOHN_SMITH_ID, TRAINEE_JOHN_SMITH_USER_ID, "John", "Smith");
    }

    static TraineeEntity traineeJohnSmithWithTrainerAnnaLee() {
        var trainee = traineeJohnSmith();
        trainee.getTrainers().add(trainerAnnaLee());
        return trainee;
    }

    static TraineeEntity traineeMiaWong() {
        return TestEntities.traineeWithId(TRAINEE_MIA_WONG_ID, TRAINEE_MIA_WONG_USER_ID, "Mia", "Wong");
    }

    static TrainerEntity trainerAnnaLee() {
        var specialization = TestEntities.crossfit();
        return TestEntities.trainerWithId(TRAINER_ANNA_LEE_ID, TRAINER_ANNA_LEE_USER_ID, "Anna", "Lee", specialization);
    }

    static TrainerEntity trainerAnnaLeeWithTraineeJohnSmith() {
        var trainer = trainerAnnaLee();
        trainer.getTrainees().add(traineeJohnSmith());
        return trainer;
    }

    static TrainerEntity trainerMarkBrown() {
        var specialization = TestEntities.fitness();
        return TestEntities.trainerWithId(
                TRAINER_MARK_BROWN_ID, TRAINER_MARK_BROWN_USER_ID, "Mark", "Brown", specialization);
    }
}
