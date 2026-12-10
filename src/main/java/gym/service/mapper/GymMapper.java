package gym.service.mapper;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.dto.request.AddTraining;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateTrainee;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainee;
import gym.dto.response.TraineeRegistration;
import gym.dto.response.Trainer;
import gym.dto.response.TrainerRegistration;
import gym.dto.response.Trainers;
import gym.dto.response.Training;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.dto.response.Trainings;
import gym.service.helper.UsernameGenerator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class GymMapper {
    public TraineeRegistration toTraineeRegistration(TraineeEntity trainee) {
        return new TraineeRegistration(toTrainee(trainee), toCredentials(trainee.getUser()));
    }

    public TrainerRegistration toTrainerRegistration(TrainerEntity trainer) {
        return new TrainerRegistration(toTrainer(trainer), toCredentials(trainer.getUser()));
    }

    public TrainingTypeReference toTrainingTypeReference(TrainingTypeEntity trainingType) {
        return new TrainingTypeReference(trainingType.getId(), trainingType.getTrainingType());
    }

    public TrainingTypes toTrainingTypes(List<TrainingTypeEntity> trainingTypes) {
        var references = trainingTypes.stream()
                .map(this::toTrainingTypeReference)
                .toList();
        return new TrainingTypes(references);
    }

    public Trainers toTrainers(List<TrainerEntity> trainers) {
        var mappedTrainers = trainers.stream()
                .map(this::toTrainerWithoutTrainees)
                .toList();
        return new Trainers(mappedTrainers);
    }

    public Trainings toTrainings(List<TrainingEntity> trainings) {
        var mappedTrainings = trainings.stream()
                .map(this::toTraining)
                .toList();
        return new Trainings(mappedTrainings);
    }

    public Trainee toTrainee(TraineeEntity trainee) {
        UserEntity user = trainee.getUser();
        var trainers = trainee.getTrainers().stream()
                .map(this::toTrainerWithoutTrainees)
                .toList();

        return new Trainee(
                trainee.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                trainers);
    }

    public Trainer toTrainer(TrainerEntity trainer) {
        UserEntity user = trainer.getUser();
        var trainees = trainer.getTrainees().stream()
                .map(this::toTraineeWithoutTrainers)
                .toList();

        return new Trainer(
                trainer.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainer.getSpecialization().getTrainingType(),
                trainees);
    }

    private static Credentials toCredentials(UserEntity user) {
        return new Credentials(user.getUsername(), user.getPassword());
    }

    public Training toTraining(TrainingEntity training) {
        return new Training(
                training.getId(),
                toTraineeWithoutTrainers(training.getTrainee()),
                toTrainerWithoutTrainees(training.getTrainer()),
                training.getTrainingName(),
                training.getTrainingType().getTrainingType(),
                training.getTrainingDate(),
                training.getTrainingDurationMinutes());
    }

    public TrainingEntity toTrainingEntity(AddTraining request, TraineeEntity trainee, TrainerEntity trainer) {
        var training = new TrainingEntity();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(request.trainingName());
        training.setTrainingType(trainer.getSpecialization());
        training.setTrainingDate(request.trainingDate());
        training.setTrainingDurationMinutes(request.trainingDurationMinutes());
        return training;
    }

    public UserEntity toUpdatedUser(UserEntity user, ChangePassword request) {
        var updatedUser = copyUser(user);
        updatedUser.setPassword(request.newPassword());
        return updatedUser;
    }

    public UserEntity toUpdatedUser(UserEntity user, boolean isActive) {
        var updatedUser = copyUser(user);
        updatedUser.setActive(isActive);
        return updatedUser;
    }

    public TraineeEntity toUpdatedTrainee(TraineeEntity trainee, UpdateTrainee request) {
        var updatedTrainee = new TraineeEntity();
        updatedTrainee.setId(trainee.getId());
        updatedTrainee.setUser(toUpdatedUser(trainee.getUser(), request.firstName(), request.lastName()));
        updatedTrainee.setDateOfBirth(request.dateOfBirth() != null ? request.dateOfBirth() : trainee.getDateOfBirth());
        updatedTrainee.setAddress(request.address() != null ? request.address() : trainee.getAddress());
        updatedTrainee.setTrainers(trainee.getTrainers());
        updatedTrainee.setTrainings(trainee.getTrainings());
        return updatedTrainee;
    }

    public TrainerEntity toUpdatedTrainer(
            TrainerEntity trainer,
            UpdateTrainer request,
            Optional<TrainingTypeEntity> specialization) {
        var updatedTrainer = new TrainerEntity();
        updatedTrainer.setId(trainer.getId());
        updatedTrainer.setUser(toUpdatedUser(trainer.getUser(), request.firstName(), request.lastName()));
        updatedTrainer.setSpecialization(specialization.orElse(trainer.getSpecialization()));
        updatedTrainer.setTrainees(trainer.getTrainees());
        return updatedTrainer;
    }

    private static UserEntity toUpdatedUser(UserEntity user, String firstName, String lastName) {
        var updatedUser = copyUser(user);
        updatedUser.setFirstName(firstName);
        updatedUser.setLastName(lastName);
        return updatedUser;
    }

    private static UserEntity copyUser(UserEntity user) {
        var copy = new UserEntity();
        copy.setId(user.getId());
        copy.setFirstName(user.getFirstName());
        copy.setLastName(user.getLastName());
        copy.setPassword(user.getPassword());
        copy.setActive(user.isActive());
        copy.setUsername(user.getUsername());
        copy.setBaseUsername(user.getBaseUsername());
        copy.setUsernameSuffix(user.getUsernameSuffix());
        return copy;
    }

    public TraineeEntity toTraineeEntity(
            CreateTrainee request,
            UsernameGenerator.UsernameGenerationResult username,
            String password) {
        var user = new UserEntity();

        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPassword(password);
        user.setActive(true);

        user.setUsername(username.username());
        user.setBaseUsername(username.baseUsername());
        user.setUsernameSuffix(username.suffix());

        var traineeEntity = new TraineeEntity();
        traineeEntity.setUser(user);
        traineeEntity.setDateOfBirth(request.dateOfBirth());
        traineeEntity.setAddress(request.address());

        return traineeEntity;
    }

    public TrainerEntity toTrainerEntity(
            CreateTrainer request,
            UsernameGenerator.UsernameGenerationResult username,
            TrainingTypeEntity specialization,
            String password) {
        var user = new UserEntity();

        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPassword(password);
        user.setActive(true);

        user.setUsername(username.username());
        user.setBaseUsername(username.baseUsername());
        user.setUsernameSuffix(username.suffix());

        var trainerEntity = new TrainerEntity();
        trainerEntity.setUser(user);
        trainerEntity.setSpecialization(specialization);

        return trainerEntity;
    }

    public Trainer toTrainerWithoutTrainees(TrainerEntity trainer) {

        UserEntity user = trainer.getUser();
        return new Trainer(
                trainer.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainer.getSpecialization().getTrainingType(),
                null);
    }

    private Trainee toTraineeWithoutTrainers(TraineeEntity trainee) {
        UserEntity user = trainee.getUser();
        return new Trainee(
                trainee.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                null);
    }
}
