package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.client.enums.ActionType;
import gym.enums.TrainingType;
import gym.enums.Role;
import gym.monitoring.GymMetrics;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.UserIdView;
import gym.repository.UserRepository;
import gym.service.event.TrainingsDeletedEvent;
import gym.service.exception.CannotRegisterTraineeException;
import gym.service.exception.IncorrectCurrentPasswordException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.helper.PasswordGenerator;
import gym.service.helper.UsernameGenerator;
import gym.service.helper.UsernameGenerator.UsernameGenerationResult;
import gym.service.mapper.AnalyticsEventMapper;
import gym.service.mapper.GymMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    private static final Long ID = 1L;
    private static final Long OTHER_ID = 2L;
    private static final Long USER_ID = 10L;
    private static final LocalDate BIRTH_DATE = LocalDate.of(1990, 5, 17);
    private static final String USERNAME = "John_Smith";
    private static final String OTHER_USERNAME = "Mia_Wong";
    private static final Long OTHER_USER_ID = 11L;
    private static final String PASSWORD = "secret12345";
    private static final String PASSWORD_HASH = "{bcrypt}old";
    private static final String NEW_PASSWORD = "newPassword1!";
    private static final String NEW_PASSWORD_HASH = "{bcrypt}new";
    private static final String TOKEN = "access-token";
    private static final String TRACE_ID = "11111111-2222-3333-4444-555555555555";

    @Mock
    private TraineeRepository traineeRepository;
    @Mock
    private TrainerRepository trainerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private UsernameGenerator usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;
    @Mock
    private GymMetrics gymMetrics;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private TraineeService service;

    @BeforeEach
    void setUp() {
        service = new TraineeService(
                traineeRepository,
                trainerRepository,
                userRepository,
                authenticationService,
                usernameGenerator,
                passwordGenerator,
                new GymMapper(),
                gymMetrics,
                new AnalyticsEventMapper(),
                eventPublisher);
    }

    private static UserEntity user() {
        var user = new UserEntity();
        user.setFirstName("John");
        user.setLastName("Smith");
        user.setPassword(PASSWORD_HASH);
        user.setActive(true);
        user.setUsername(USERNAME);
        user.setBaseUsername(USERNAME);
        user.setUsernameSuffix(0);
        return user;
    }

    private static TraineeEntity trainee() {
        var user = user();
        user.setId(USER_ID);
        var trainee = new TraineeEntity();
        trainee.setId(ID);
        trainee.setUser(user);
        trainee.setDateOfBirth(BIRTH_DATE);
        trainee.setAddress("1 Main St");
        return trainee;
    }

    private static TraineeEntity otherTrainee() {
        var trainee = trainee();
        trainee.setId(OTHER_ID);
        trainee.getUser().setId(OTHER_USER_ID);
        trainee.getUser().setUsername(OTHER_USERNAME);
        return trainee;
    }

    private static TrainerEntity trainer(Long id, String username) {
        var user = user();
        user.setUsername(username);
        var specialization = new TrainingTypeEntity();
        specialization.setTrainingType(TrainingType.FITNESS);
        var trainer = new TrainerEntity();
        trainer.setId(id);
        trainer.setUser(user);
        trainer.setSpecialization(specialization);
        return trainer;
    }

    private static TrainingEntity training(TrainerEntity trainer) {
        var training = new TrainingEntity();
        training.setTrainer(trainer);
        training.setTrainingDate(LocalDate.now().plusWeeks(1).atTime(10, 0));
        training.setTrainingDurationMinutes(60);
        return training;
    }

    @Test
    void createTrainee_savesTraineeWithNewUser_returnsProfile() {
        var usernameResult = new UsernameGenerationResult(USERNAME, USERNAME, 0);
        when(usernameGenerator.generate("John", "Smith")).thenReturn(usernameResult);
        when(passwordGenerator.generate()).thenReturn(PASSWORD_HASH);
        when(traineeRepository.save(any())).then(invocation -> {
            TraineeEntity trainee = invocation.getArgument(0);
            trainee.setId(ID);
            trainee.getUser().setId(USER_ID);
            return trainee;
        });

        var request = new CreateTrainee("John", "Smith", BIRTH_DATE, "1 Main St");
        Trainee result = service.createTrainee(request);

        var expectedTrainee = new Trainee(ID, USERNAME, "John", "Smith", BIRTH_DATE, "1 Main St", List.of());
        assertEquals(expectedTrainee, result);
        verify(traineeRepository).save(argThat(t -> t.getUser().getUsername().equals(USERNAME)
                && t.getUser().getPassword().equals(PASSWORD_HASH)
                && t.getUser().isActive()
                && t.getDateOfBirth().equals(BIRTH_DATE)
                && t.getAddress().equals("1 Main St")));
        verify(usernameGenerator).generate("John", "Smith");
        verify(passwordGenerator).generate();
        verify(authenticationService).createState(USER_ID);
        verify(gymMetrics).countRegistration(Role.TRAINEE);
    }

    @Test
    void createTrainee_usernameTakenConcurrently_throwsCannotRegister() {
        var usernameResult = new UsernameGenerationResult(USERNAME, USERNAME, 0);
        when(usernameGenerator.generate("John", "Smith")).thenReturn(usernameResult);
        when(passwordGenerator.generate()).thenReturn(PASSWORD_HASH);
        var violation = new DataIntegrityViolationException("uq_users_username");
        when(traineeRepository.save(any())).thenThrow(violation);

        var request = new CreateTrainee("John", "Smith", BIRTH_DATE, "1 Main St");
        var exception = assertThrows(CannotRegisterTraineeException.class, () -> service.createTrainee(request));

        assertEquals(violation, exception.getCause());
        verify(usernameGenerator).generate("John", "Smith");
        verify(passwordGenerator).generate();
        verify(traineeRepository).save(any());
        verifyNoInteractions(gymMetrics, authenticationService);
    }

    @Test
    void findByUsername_otherTraineeExists_returnsProfileWithTrainers() {
        TraineeEntity otherTrainee = otherTrainee();
        otherTrainee.getTrainers().add(trainer(3L, "Anna_Lee"));
        when(traineeRepository.findByUsername(OTHER_USERNAME)).thenReturn(Optional.of(otherTrainee));

        var expectedTrainer = new Trainer(3L, "Anna_Lee", "John", "Smith", TrainingType.FITNESS, null);
        var expectedTrainers = List.of(expectedTrainer);
        var expectedTrainee = new Trainee(
                OTHER_ID, OTHER_USERNAME, "John", "Smith", BIRTH_DATE, "1 Main St", expectedTrainers);
        assertEquals(Optional.of(expectedTrainee), service.findByUsername(OTHER_USERNAME));
        verify(traineeRepository).findByUsername(OTHER_USERNAME);
    }

    @Test
    void findByUsername_missing_returnsEmpty() {
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertTrue(service.findByUsername(USERNAME).isEmpty());
        verify(traineeRepository).findByUsername(USERNAME);
    }

    @Test
    void getUserId_existingTrainee_returnsIdOfItsUser() {
        UserIdView view = () -> USER_ID;
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.of(view));

        assertEquals(USER_ID, service.getUserId(ID));

        verify(traineeRepository).findUserIdByTraineeId(ID);
    }

    @Test
    void getUserId_missingTrainee_throwsProfileNotFound() {
        when(traineeRepository.findUserIdByTraineeId(ID)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> service.getUserId(ID));

        verify(traineeRepository).findUserIdByTraineeId(ID);
    }

    @Test
    void getUserIdByUsername_existingTrainee_returnsIdOfItsUser() {
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee()));

        assertEquals(USER_ID, service.getUserIdByUsername(USERNAME));

        verify(traineeRepository).findByUsername(USERNAME);
    }

    @Test
    void getUserIdByUsername_missingTrainee_throwsProfileNotFound() {
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> service.getUserIdByUsername(USERNAME));

        verify(traineeRepository).findByUsername(USERNAME);
    }

    @Test
    void changePassword_ownTrainee_updatesPasswordByUserId() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee()));
        when(passwordGenerator.matches(PASSWORD, PASSWORD_HASH)).thenReturn(true);
        when(passwordGenerator.encode(NEW_PASSWORD)).thenReturn(NEW_PASSWORD_HASH);

        var request = new ChangePassword(PASSWORD, NEW_PASSWORD);
        service.changePassword(USER_ID, ID, request);

        var inOrder = inOrder(userRepository, traineeRepository);
        inOrder.verify(userRepository).findLockedById(USER_ID);
        inOrder.verify(traineeRepository).findById(ID);
        verify(userRepository).save(argThat(u -> u.getId().equals(USER_ID)
                && u.getUsername().equals(USERNAME)
                && u.getPassword().equals(NEW_PASSWORD_HASH)));
        verify(authenticationService).revokeTokens(USER_ID);
        verify(passwordGenerator).matches(PASSWORD, PASSWORD_HASH);
        verify(passwordGenerator).encode(NEW_PASSWORD);
    }

    @Test
    void changePassword_wrongCurrentPassword_throwsAndUpdatesNothing() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee()));
        when(passwordGenerator.matches(PASSWORD, PASSWORD_HASH)).thenReturn(false);

        var request = new ChangePassword(PASSWORD, NEW_PASSWORD);
        assertThrows(IncorrectCurrentPasswordException.class, () -> service.changePassword(USER_ID, ID, request));

        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);
        verify(passwordGenerator).matches(PASSWORD, PASSWORD_HASH);
        verify(passwordGenerator, never()).encode(any());
        verify(userRepository, never()).save(any());
        verifyNoInteractions(authenticationService);
    }

    @Test
    void changePassword_missingTrainee_throwsProfileNotFound() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.empty());

        var request = new ChangePassword(PASSWORD, NEW_PASSWORD);
        assertThrows(ProfileNotFoundException.class, () -> service.changePassword(USER_ID, ID, request));

        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(authenticationService);
    }

    @Test
    void updateTrainee_missingAddress_keepsOldAddressAndUsername() {
        TraineeEntity trainee = trainee();
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        when(traineeRepository.save(any())).then(returnsFirstArg());
        LocalDate newBirthDate = LocalDate.of(1991, 1, 1);

        var request = new UpdateTrainee("John", "Brown", newBirthDate, null);
        Trainee result = service.updateTrainee(USER_ID, ID, request);

        var expectedTrainee = new Trainee(ID, USERNAME, "John", "Brown", newBirthDate, "1 Main St", List.of());
        assertEquals(expectedTrainee, result);
        var inOrder = inOrder(userRepository, traineeRepository);
        inOrder.verify(userRepository).findLockedById(USER_ID);
        inOrder.verify(traineeRepository).findById(ID);
        verify(traineeRepository).save(argThat(t -> t != trainee
                && t.getId().equals(ID)
                && t.getUser().getId().equals(USER_ID)
                && t.getUser().getLastName().equals("Brown")
                && t.getDateOfBirth().equals(newBirthDate)
                && t.getTrainers() == trainee.getTrainers()
                && t.getTrainings() == trainee.getTrainings()));
    }

    @Test
    void updateAssignedTrainers_replacesTrainers() {
        TraineeEntity trainee = trainee();
        TrainerEntity keptTrainer = trainer(1L, "Anna_Lee");
        TrainerEntity removedTrainer = trainer(2L, "Mark_Brown");
        TrainerEntity addedTrainer = trainer(3L, "Leo_Stone");

        trainee.getTrainers().addAll(Set.of(keptTrainer, removedTrainer));
        Set<Long> trainerIds = Set.of(1L, 3L);
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        List<TrainerEntity> foundTrainers = List.of(keptTrainer, addedTrainer);
        when(trainerRepository.findAllByIds(trainerIds)).thenReturn(foundTrainers);

        var request = new UpdateAssignedTrainers(trainerIds);
        Trainee result = service.updateAssignedTrainers(USER_ID, ID, request);

        assertEquals(Set.of(keptTrainer, addedTrainer), trainee.getTrainers());
        var expectedKept = new Trainer(1L, "Anna_Lee", "John", "Smith", TrainingType.FITNESS, null);
        var expectedAdded = new Trainer(3L, "Leo_Stone", "John", "Smith", TrainingType.FITNESS, null);
        assertEquals(ID, result.id());
        assertEquals(Set.of(expectedKept, expectedAdded), Set.copyOf(result.trainers()));
        var inOrder = inOrder(userRepository, traineeRepository);
        inOrder.verify(userRepository).findLockedById(USER_ID);
        inOrder.verify(traineeRepository).findById(ID);
        verify(trainerRepository).findAllByIds(trainerIds);
    }

    @Test
    void updateAssignedTrainers_unknownTrainer_throwsAndChangesNothing() {
        TraineeEntity trainee = trainee();
        TrainerEntity knownTrainer = trainer(1L, "Anna_Lee");
        Set<Long> trainerIds = Set.of(1L, 3L);
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findAllByIds(trainerIds)).thenReturn(List.of(knownTrainer));

        var request = new UpdateAssignedTrainers(trainerIds);
        assertThrows(ProfileNotFoundException.class,
                () -> service.updateAssignedTrainers(USER_ID, ID, request));

        assertTrue(trainee.getTrainers().isEmpty());
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);
        verify(trainerRepository).findAllByIds(trainerIds);
    }

    @Test
    void updateTrainee_missingTrainee_throwsProfileNotFound() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.empty());

        var request = new UpdateTrainee("Jack", "Smith", null, null);
        assertThrows(ProfileNotFoundException.class, () -> service.updateTrainee(USER_ID, ID, request));
        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository).findById(ID);
    }

    @Test
    void switchActive_activeUser_deactivates() {
        TraineeEntity trainee = trainee();
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));

        boolean isActive = service.switchActive(USER_ID, ID);

        assertFalse(isActive);
        assertTrue(trainee.getUser().isActive());
        var inOrder = inOrder(userRepository, traineeRepository);
        inOrder.verify(userRepository).findLockedById(USER_ID);
        inOrder.verify(traineeRepository).findById(ID);
        verify(userRepository).save(argThat(u -> u.getId().equals(USER_ID)
                && u.getUsername().equals(USERNAME)
                && !u.isActive()));
        verify(authenticationService).revokeTokens(USER_ID);
    }

    @Test
    void deleteProfile_exists_deletesTrainee() {
        TraineeEntity trainee = trainee();
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));

        service.deleteProfile(TOKEN, TRACE_ID, USER_ID, USERNAME);

        var inOrder = inOrder(userRepository, traineeRepository);
        inOrder.verify(userRepository).findLockedById(USER_ID);
        inOrder.verify(traineeRepository).findByUsername(USERNAME);
        verify(traineeRepository).delete(trainee);
        verify(authenticationService).deleteState(USER_ID);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void deleteProfile_withTrainings_publishesDeleteEvents() {
        var trainerUsername = "Anna_Lee";
        TraineeEntity trainee = trainee();
        trainee.getTrainings().add(training(trainer(2L, trainerUsername)));
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));

        service.deleteProfile(TOKEN, TRACE_ID, USER_ID, USERNAME);

        verify(traineeRepository).delete(trainee);
        verify(eventPublisher).publishEvent(argThat((TrainingsDeletedEvent event) ->
                event.accessToken().equals(TOKEN)
                        && event.trainings().trainings().size() == 1
                        && event.trainings().trainings().getFirst().actionType() == ActionType.DELETE
                        && event.trainings().trainings().getFirst().trainerUsername().equals(trainerUsername)));
    }

    @Test
    void deleteProfile_missing_throwsAndDeletesNothing() {
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> service.deleteProfile(TOKEN, TRACE_ID, USER_ID, USERNAME));

        verify(userRepository).findLockedById(USER_ID);
        verify(traineeRepository, never()).delete(any());
        verifyNoInteractions(authenticationService);
        verify(traineeRepository).findByUsername(USERNAME);
    }
}
