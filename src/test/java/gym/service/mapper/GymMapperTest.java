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
import gym.dto.request.UpdateTrainee;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.dto.response.Training;
import gym.enums.TrainingType;
import gym.service.helper.UsernameGenerator.UsernameGenerationResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GymMapperTest {

    private static final LocalDate BIRTH_DATE = LocalDate.of(1990, 5, 17);
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 10, 0);

    private final GymMapper mapper = new GymMapper();

    private static UserEntity johnUser() {
        var user = new UserEntity();
        user.setFirstName("John");
        user.setLastName("Smith");
        user.setPassword("secret12345");
        user.setActive(true);
        user.setUsername("John_Smith");
        user.setBaseUsername("John_Smith");
        user.setUsernameSuffix(0);
        return user;
    }

    private static UserEntity annaUser() {
        var user = new UserEntity();
        user.setFirstName("Anna");
        user.setLastName("Lee");
        user.setPassword("secret67890");
        user.setActive(false);
        user.setUsername("Anna_Lee");
        user.setBaseUsername("Anna_Lee");
        user.setUsernameSuffix(0);
        return user;
    }

    private static TrainingTypeEntity trainingType(TrainingType type) {
        TrainingTypeEntity entity = mock(TrainingTypeEntity.class);
        when(entity.getTrainingType()).thenReturn(type);
        return entity;
    }

    @Test
    void toTrainee_mapsUserAndTraineeFields() {
        var trainee = new TraineeEntity();
        trainee.setId(1L);
        trainee.setUser(johnUser());
        trainee.setDateOfBirth(BIRTH_DATE);
        trainee.setAddress("1 Main St");

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, "1 Main St");
        assertEquals(expectedTrainee, mapper.toTrainee(trainee));
    }

    @Test
    void toTrainer_mapsUserAndSpecialization() {
        var trainer = new TrainerEntity();
        trainer.setId(2L);
        trainer.setUser(annaUser());
        var specialization = trainingType(TrainingType.CROSSFIT);
        trainer.setSpecialization(specialization);

        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT);
        assertEquals(expectedTrainer, mapper.toTrainer(trainer));
        verify(specialization).getTrainingType();
    }

    @Test
    void toTraining_mapsParticipantsByUsernameAndDuration() {
        var trainee = new TraineeEntity();
        trainee.setId(1L);
        trainee.setUser(johnUser());
        trainee.setDateOfBirth(BIRTH_DATE);
        var trainer = new TrainerEntity();
        trainer.setId(2L);
        trainer.setUser(annaUser());
        trainer.setSpecialization(trainingType(TrainingType.CROSSFIT));
        var crossfit = trainingType(TrainingType.CROSSFIT);
        var training = new TrainingEntity();
        training.setId(3L);
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName("Morning WOD");
        training.setTrainingType(crossfit);
        training.setTrainingDate(START);
        training.setTrainingDurationMinutes(90);

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, null);
        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT);
        var expectedTraining = new Training(
                3L, expectedTrainee, expectedTrainer, "Morning WOD", TrainingType.CROSSFIT, START, 90);
        assertEquals(expectedTraining, mapper.toTraining(training));
        verify(trainer.getSpecialization()).getTrainingType();
        verify(crossfit).getTrainingType();
    }

    @Test
    void toTrainingEntity_mapsAllRequestAndParticipantFields() {
        var trainee = new TraineeEntity();
        var trainer = new TrainerEntity();
        var specialization = trainingType(TrainingType.CROSSFIT);
        trainer.setSpecialization(specialization);
        var request = new AddTraining(1L, 2L, "Morning WOD", START, 90);

        TrainingEntity result = mapper.toTrainingEntity(request, trainee, trainer);

        assertThat(result.getTrainee()).isSameAs(trainee);
        assertThat(result.getTrainer()).isSameAs(trainer);
        assertThat(result.getTrainingName()).isEqualTo("Morning WOD");
        assertThat(result.getTrainingType()).isSameAs(specialization);
        assertThat(result.getTrainingDate()).isEqualTo(START);
        assertThat(result.getTrainingDurationMinutes()).isEqualTo(90);
        verify(specialization, never()).getTrainingType();
    }

    @Test
    void toUpdatedUserWithActiveFlag_copiesUserWithNewFlagAndLeavesOriginalUntouched() {
        var user = johnUser();
        user.setId(10L);

        UserEntity result = mapper.toUpdatedUser(user, false);

        assertThat(result).isNotSameAs(user);
        assertThat(result.isActive()).isFalse();
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getUsername()).isEqualTo("John_Smith");
        assertThat(result.getPassword()).isEqualTo("secret12345");
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void toUpdatedTrainee_changesOnlyProvidedFieldsInNewInstance() {
        var trainee = new TraineeEntity();
        trainee.setId(1L);
        trainee.setUser(johnUser());
        trainee.setDateOfBirth(BIRTH_DATE);
        trainee.setAddress("1 Main St");

        var request = new UpdateTrainee(1L, null, "Brown", null, "2 New Rd");
        TraineeEntity result = mapper.toUpdatedTrainee(trainee, request);

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Brown", BIRTH_DATE, "2 New Rd");
        var originalTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, "1 Main St");
        assertThat(result).isNotSameAs(trainee);
        assertThat(result.getUser()).isNotSameAs(trainee.getUser());
        assertThat(result.getUser().getPassword()).isEqualTo("secret12345");
        assertEquals(expectedTrainee, mapper.toTrainee(result));
        assertEquals(originalTrainee, mapper.toTrainee(trainee));
    }

    @Test
    void toUpdatedUser_copiesUserWithNewPasswordAndLeavesOriginalUntouched() {
        var user = johnUser();
        user.setId(10L);
        var request = new ChangePassword(1L, "newPassword1");

        UserEntity result = mapper.toUpdatedUser(user, request);

        assertThat(result).isNotSameAs(user);
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getFirstName()).isEqualTo("John");
        assertThat(result.getLastName()).isEqualTo("Smith");
        assertThat(result.getPassword()).isEqualTo("newPassword1");
        assertThat(result.isActive()).isTrue();
        assertThat(result.getUsername()).isEqualTo("John_Smith");
        assertThat(result.getBaseUsername()).isEqualTo("John_Smith");
        assertThat(result.getUsernameSuffix()).isZero();
        assertThat(user.getPassword()).isEqualTo("secret12345");
    }

    @Test
    void toUpdatedTrainer_changesNamesAndSpecializationInNewInstance() {
        var trainer = new TrainerEntity();
        trainer.setId(1L);
        trainer.setUser(annaUser());
        trainer.setSpecialization(trainingType(TrainingType.FITNESS));

        var specialization = Optional.of(trainingType(TrainingType.CROSSFIT));
        var request = new UpdateTrainer(1L, "Hanna", null, TrainingType.CROSSFIT);
        TrainerEntity result = mapper.toUpdatedTrainer(trainer, request, specialization);

        var expectedTrainer = new Trainer(1L, "Anna_Lee", "Hanna", "Lee", TrainingType.CROSSFIT);
        var originalTrainer = new Trainer(1L, "Anna_Lee", "Anna", "Lee", TrainingType.FITNESS);
        assertThat(result).isNotSameAs(trainer);
        assertThat(result.getUser()).isNotSameAs(trainer.getUser());
        assertEquals(expectedTrainer, mapper.toTrainer(result));
        assertEquals(originalTrainer, mapper.toTrainer(trainer));
        verify(trainer.getSpecialization()).getTrainingType();
        verify(specialization.get()).getTrainingType();
    }

    @Test
    void toUpdatedTrainer_noSpecialization_keepsCurrentOne() {
        var trainer = new TrainerEntity();
        var currentSpecialization = trainingType(TrainingType.FITNESS);
        trainer.setUser(annaUser());
        trainer.setSpecialization(currentSpecialization);

        var request = new UpdateTrainer(1L, null, "Brown", null);
        TrainerEntity result = mapper.toUpdatedTrainer(trainer, request, Optional.empty());

        assertThat(result.getSpecialization()).isSameAs(currentSpecialization);
        assertThat(result.getUser().getLastName()).isEqualTo("Brown");
        verify(currentSpecialization, never()).getTrainingType();
    }

    @Test
    void toTraineeEntity_buildsActiveUserWithGeneratedUsername() {
        var request = new CreateTrainee("John", "Smith", BIRTH_DATE, "1 Main St");
        var username = new UsernameGenerationResult("John_Smith_1", "John_Smith", 1);

        TraineeEntity result = mapper.toTraineeEntity(request, username, "secret12345");

        var expectedUser = johnUser();
        expectedUser.setUsername("John_Smith_1");
        expectedUser.setUsernameSuffix(1);
        var expectedTrainee = new TraineeEntity();
        expectedTrainee.setUser(expectedUser);
        expectedTrainee.setDateOfBirth(BIRTH_DATE);
        expectedTrainee.setAddress("1 Main St");
        assertThat(result).usingRecursiveComparison().isEqualTo(expectedTrainee);
    }

    @Test
    void toTrainerEntity_buildsActiveUserWithGeneratedUsernameAndSpecialization() {
        var crossfit = new TrainingTypeEntity();
        crossfit.setId(2L);
        crossfit.setTrainingType(TrainingType.CROSSFIT);
        var request = new CreateTrainer("Anna", "Lee", TrainingType.CROSSFIT);
        var username = new UsernameGenerationResult("Anna_Lee", "Anna_Lee", 0);

        TrainerEntity result = mapper.toTrainerEntity(request, username, crossfit, "secret67890");

        var expectedUser = annaUser();
        expectedUser.setActive(true);
        var expectedTrainer = new TrainerEntity();
        expectedTrainer.setUser(expectedUser);
        expectedTrainer.setSpecialization(crossfit);
        assertThat(result).usingRecursiveComparison().isEqualTo(expectedTrainer);
    }
}
