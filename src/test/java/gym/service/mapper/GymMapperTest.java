package gym.service.mapper;

import gym.data.AuthenticationStateEntity;
import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.dto.request.AddTraining;
import gym.dto.request.CreateTrainee;
import gym.dto.request.CreateTrainer;
import gym.dto.request.UpdateTrainee;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.Training;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.dto.response.Trainings;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.service.helper.UsernameGenerator.UsernameGenerationResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
    private static final Instant FAILED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant LOCKED_UNTIL = Instant.parse("2026-12-01T10:05:00Z");

    private final GymMapper mapper = new GymMapper();

    private static UserEntity johnUser() {
        var user = new UserEntity();
        user.setFirstName("John");
        user.setLastName("Smith");
        user.setPassword("secret12345");
        user.setActive(true);
        user.setUsername("John_Smith");
        user.setRole(Role.TRAINEE);
        user.setBaseUsername("John_Smith");
        user.setUsernameSuffix(0);
        var state = new AuthenticationStateEntity();
        state.setUser(user);
        user.setAuthenticationState(state);
        return user;
    }

    private static UserEntity annaUser() {
        var user = new UserEntity();
        user.setFirstName("Anna");
        user.setLastName("Lee");
        user.setPassword("secret67890");
        user.setActive(false);
        user.setUsername("Anna_Lee");
        user.setRole(Role.TRAINER);
        user.setBaseUsername("Anna_Lee");
        user.setUsernameSuffix(0);
        var state = new AuthenticationStateEntity();
        state.setUser(user);
        user.setAuthenticationState(state);
        return user;
    }

    private static TrainingTypeEntity trainingType(TrainingType type) {
        TrainingTypeEntity entity = mock(TrainingTypeEntity.class);
        when(entity.getTrainingType()).thenReturn(type);
        return entity;
    }

    private static TraineeEntity johnTrainee() {
        var trainee = new TraineeEntity();
        trainee.setId(1L);
        trainee.setUser(johnUser());
        trainee.setDateOfBirth(BIRTH_DATE);
        trainee.setAddress("1 Main St");
        return trainee;
    }

    private static TrainerEntity annaTrainer() {
        var trainer = new TrainerEntity();
        trainer.setId(2L);
        trainer.setUser(annaUser());
        trainer.setSpecialization(trainingType(TrainingType.CROSSFIT));
        return trainer;
    }

    @Test
    void toTrainee_mapsUserTraineeFieldsAndTrainersWithoutNestedTrainees() {
        var trainee = johnTrainee();
        var trainer = annaTrainer();
        trainee.getTrainers().add(trainer);
        trainer.getTrainees().add(trainee);

        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT, null);
        var expectedTrainers = List.of(expectedTrainer);
        var expectedTrainee = new Trainee(
                1L, "John_Smith", "John", "Smith", BIRTH_DATE, "1 Main St", expectedTrainers);
        assertEquals(expectedTrainee, mapper.toTrainee(trainee));
        verify(trainer.getSpecialization()).getTrainingType();
    }

    @Test
    void toTrainer_mapsUserSpecializationAndTraineesWithoutNestedTrainers() {
        var trainer = annaTrainer();
        var trainee = johnTrainee();
        trainer.getTrainees().add(trainee);
        trainee.getTrainers().add(trainer);

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, "1 Main St", null);
        var expectedTrainees = List.of(expectedTrainee);
        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT, expectedTrainees);
        assertEquals(expectedTrainer, mapper.toTrainer(trainer));
        verify(trainer.getSpecialization()).getTrainingType();
    }

    @Test
    void toTrainingTypeReference_mapsIdAndType() {
        var fitness = new TrainingTypeEntity();
        fitness.setId(3L);
        fitness.setTrainingType(TrainingType.FITNESS);

        var expectedReference = new TrainingTypeReference(3L, TrainingType.FITNESS);
        assertEquals(expectedReference, mapper.toTrainingTypeReference(fitness));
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

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, null, null);
        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT, null);
        var expectedTraining = new Training(
                3L, expectedTrainee, expectedTrainer, "Morning WOD", TrainingType.CROSSFIT, START, 90);
        assertEquals(expectedTraining, mapper.toTraining(training));
        verify(trainer.getSpecialization()).getTrainingType();
        verify(crossfit).getTrainingType();
    }

    @Test
    void toTrainingTypes_wrapsMappedReferences() {
        var fitness = new TrainingTypeEntity();
        fitness.setId(3L);
        fitness.setTrainingType(TrainingType.FITNESS);

        var expectedReference = new TrainingTypeReference(3L, TrainingType.FITNESS);
        var expectedTrainingTypes = new TrainingTypes(List.of(expectedReference));
        assertEquals(expectedTrainingTypes, mapper.toTrainingTypes(List.of(fitness)));
    }

    @Test
    void toTrainers_wrapsTrainersWithoutNestedTrainees() {
        var trainer = annaTrainer();
        trainer.getTrainees().add(johnTrainee());

        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT, null);
        assertEquals(new Trainers(List.of(expectedTrainer)), mapper.toTrainers(List.of(trainer)));
        verify(trainer.getSpecialization()).getTrainingType();
    }

    @Test
    void toTrainings_wrapsMappedTrainings() {
        var trainee = johnTrainee();
        var trainer = annaTrainer();
        var crossfit = trainingType(TrainingType.CROSSFIT);
        var training = new TrainingEntity();
        training.setId(3L);
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName("Morning WOD");
        training.setTrainingType(crossfit);
        training.setTrainingDate(START);
        training.setTrainingDurationMinutes(90);

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, "1 Main St", null);
        var expectedTrainer = new Trainer(2L, "Anna_Lee", "Anna", "Lee", TrainingType.CROSSFIT, null);
        var expectedTraining = new Training(
                3L, expectedTrainee, expectedTrainer, "Morning WOD", TrainingType.CROSSFIT, START, 90);
        assertEquals(new Trainings(List.of(expectedTraining)), mapper.toTrainings(List.of(training)));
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

        UserEntity result = mapper.toUpdatedUser(user, false, 5);

        assertThat(result).isNotSameAs(user);
        assertThat(result.isActive()).isFalse();
        assertThat(result.getAuthenticationState().getTokenVersion()).isEqualTo(5);
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getUsername()).isEqualTo("John_Smith");
        assertThat(result.getPassword()).isEqualTo("secret12345");
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void toUserWithTokenVersion_copiesUserWithNewVersionAndLeavesOriginalUntouched() {
        var user = johnUser();
        user.setId(10L);

        UserEntity result = mapper.toUserWithTokenVersion(user, 5);

        assertThat(result).isNotSameAs(user);
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getAuthenticationState().getTokenVersion()).isEqualTo(5);
        assertThat(result.getPassword()).isEqualTo("secret12345");
        assertThat(result.isActive()).isTrue();
        assertThat(user.getAuthenticationState().getTokenVersion()).isZero();
    }

    @Test
    void toLockedUser_copiesStateWithLockAndLeavesOriginalUntouched() {
        var user = johnUser();
        var state = user.getAuthenticationState();
        state.setId(20L);
        state.setFailedAttempts(2);

        UserEntity result = mapper.toLockedUser(user, FAILED_AT, LOCKED_UNTIL, 5);

        var lockedState = result.getAuthenticationState();
        assertThat(lockedState).isNotSameAs(state);
        assertThat(lockedState.getUser()).isSameAs(result);
        assertThat(lockedState.getId()).isEqualTo(20L);
        assertThat(lockedState.getTokenVersion()).isEqualTo(5);
        assertThat(lockedState.getFailedAttempts()).isZero();
        assertThat(lockedState.getLastFailedAt()).isEqualTo(FAILED_AT);
        assertThat(lockedState.getLockedUntil()).isEqualTo(LOCKED_UNTIL);
        assertThat(state.getFailedAttempts()).isEqualTo(2);
        assertThat(state.getLockedUntil()).isNull();
    }

    @Test
    void toUpdatedTrainee_missingDateOfBirth_keepsCurrentOneInNewInstance() {
        var trainee = johnTrainee();

        var request = new UpdateTrainee("John", "Brown", null, "2 New Rd");
        TraineeEntity result = mapper.toUpdatedTrainee(trainee, request);

        var expectedTrainee = new Trainee(1L, "John_Smith", "John", "Brown", BIRTH_DATE, "2 New Rd", List.of());
        var originalTrainee = new Trainee(1L, "John_Smith", "John", "Smith", BIRTH_DATE, "1 Main St", List.of());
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

        UserEntity result = mapper.toUpdatedUser(user, "newHash", 5);

        assertThat(result).isNotSameAs(user);
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getFirstName()).isEqualTo("John");
        assertThat(result.getLastName()).isEqualTo("Smith");
        assertThat(result.getPassword()).isEqualTo("newHash");
        assertThat(result.getRole()).isEqualTo(Role.TRAINEE);
        assertThat(result.getAuthenticationState().getTokenVersion()).isEqualTo(5);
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
        var request = new UpdateTrainer("Hanna", "Lee", TrainingType.CROSSFIT);
        TrainerEntity result = mapper.toUpdatedTrainer(trainer, request, specialization);

        var expectedTrainer = new Trainer(1L, "Anna_Lee", "Hanna", "Lee", TrainingType.CROSSFIT, List.of());
        var originalTrainer = new Trainer(1L, "Anna_Lee", "Anna", "Lee", TrainingType.FITNESS, List.of());
        assertThat(result).isNotSameAs(trainer);
        assertThat(result.getUser()).isNotSameAs(trainer.getUser());
        assertThat(result.getTrainees()).isSameAs(trainer.getTrainees());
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

        var request = new UpdateTrainer("Anna", "Brown", null);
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
