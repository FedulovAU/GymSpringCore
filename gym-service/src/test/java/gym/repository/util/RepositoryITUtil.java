package gym.repository.util;

import gym.data.AuthenticationStateEntity;
import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.enums.Role;
import gym.enums.TrainingType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class RepositoryITUtil {
    private RepositoryITUtil() {
    }

    public static UserEntity buildUserEntity(String username, Role role) {
        var bits = username.split("_");
        var firstName = bits[0];
        var lastName = bits[1];

        var user = new UserEntity();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setBaseUsername(username);
        user.setPassword("{noop}Secret12345!");
        user.setActive(true);
        user.setRole(role);
        return user;
    }

    public static UserEntity buildUserEntity(String baseUsername, Role role, int usernameSuffix) {
        var user = buildUserEntity(baseUsername, role);
        user.setUsername(baseUsername + "_" + usernameSuffix);
        user.setUsernameSuffix(usernameSuffix);
        return user;
    }

    public static TraineeEntity buildTraineeEntity(String username) {
        var trainee = new TraineeEntity();
        trainee.setUser(buildUserEntity(username, Role.TRAINEE));
        trainee.setDateOfBirth(LocalDate.of(1990, 5, 17));
        trainee.setAddress("12 Oak St");
        return trainee;
    }

    public static TrainerEntity buildTrainerEntity(String username, TrainingType specialization) {
        var trainer = new TrainerEntity();
        trainer.setUser(buildUserEntity(username, Role.TRAINER));
        trainer.setSpecialization(buildTrainingTypeEntity(specialization));
        return trainer;
    }

    public static TrainingTypeEntity buildTrainingTypeEntity(TrainingType trainingType) {
        var id = switch (trainingType) {
            case BODY_BUILDING -> 1L;
            case CROSSFIT -> 2L;
            case FITNESS -> 3L;
        };

        var trainingTypeEntity = new TrainingTypeEntity();
        trainingTypeEntity.setId(id);
        trainingTypeEntity.setTrainingType(trainingType);
        return trainingTypeEntity;
    }

    public static TrainingEntity buildTrainingEntity(
            TraineeEntity trainee,
            TrainerEntity trainer,
            String name,
            LocalDateTime date) {
        var training = new TrainingEntity();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(name);
        training.setTrainingType(trainer.getSpecialization());
        training.setTrainingDate(date);
        training.setTrainingDurationMinutes(60);
        return training;
    }

    public static AuthenticationStateEntity buildAuthenticationStateEntity(long userId, int tokenVersion) {
        var state = new AuthenticationStateEntity();
        state.setUserId(userId);
        state.setTokenVersion(tokenVersion);
        return state;
    }
}
