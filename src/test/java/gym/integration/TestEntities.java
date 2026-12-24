package gym.integration;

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

public final class TestEntities {
    public static final String PASSWORD = "Secret12345!";
    public static final LocalDate BIRTH_DATE = LocalDate.of(1990, 5, 17);
    public static final String ADDRESS = "12 Oak St";
    public static final int DURATION_MINUTES = 60;

    private TestEntities() {
    }

    public static UserEntity user(String firstName, String lastName, Role role) {
        var username = firstName + "_" + lastName;
        var user = new UserEntity();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setBaseUsername(username);
        user.setPassword("{noop}" + PASSWORD);
        user.setActive(true);
        user.setRole(role);
        return user;
    }

    public static AuthenticationStateEntity authenticationState(Long userId, int tokenVersion) {
        var state = new AuthenticationStateEntity();
        state.setUserId(userId);
        state.setTokenVersion(tokenVersion);
        return state;
    }

    public static TraineeEntity trainee(String firstName, String lastName) {
        var trainee = new TraineeEntity();
        trainee.setUser(user(firstName, lastName, Role.TRAINEE));
        trainee.setDateOfBirth(BIRTH_DATE);
        trainee.setAddress(ADDRESS);
        return trainee;
    }

    public static TrainerEntity trainer(String firstName, String lastName, TrainingTypeEntity specialization) {
        var trainer = new TrainerEntity();
        trainer.setUser(user(firstName, lastName, Role.TRAINER));
        trainer.setSpecialization(specialization);
        return trainer;
    }

    public static TraineeEntity traineeWithId(Long id, Long userId, String firstName, String lastName) {
        var trainee = trainee(firstName, lastName);
        trainee.setId(id);
        trainee.getUser().setId(userId);
        return trainee;
    }

    public static TrainerEntity trainerWithId(
            Long id,
            Long userId,
            String firstName,
            String lastName,
            TrainingTypeEntity specialization) {
        var trainer = trainer(firstName, lastName, specialization);
        trainer.setId(id);
        trainer.getUser().setId(userId);
        return trainer;
    }

    public static TrainingEntity training(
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
        training.setTrainingDurationMinutes(DURATION_MINUTES);
        return training;
    }

    public static TrainingTypeEntity bodyBuilding() {
        return trainingType(1L, TrainingType.BODY_BUILDING);
    }

    public static TrainingTypeEntity crossfit() {
        return trainingType(2L, TrainingType.CROSSFIT);
    }

    public static TrainingTypeEntity fitness() {
        return trainingType(3L, TrainingType.FITNESS);
    }

    private static TrainingTypeEntity trainingType(Long id, TrainingType type) {
        var trainingType = new TrainingTypeEntity();
        trainingType.setId(id);
        trainingType.setTrainingType(type);
        return trainingType;
    }
}
