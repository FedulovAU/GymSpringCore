package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.enums.TrainingType;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.dto.response.TrainerRegistration;
import gym.dto.response.Trainers;
import gym.enums.Role;
import gym.monitoring.GymMetrics;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingTypeRepository;
import gym.repository.UserRepository;
import gym.service.exception.AuthenticationException;
import gym.service.exception.CannotRegisterTrainerException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.helper.PasswordGenerator;
import gym.service.helper.UsernameGenerator;
import gym.service.helper.UsernameGenerator.UsernameGenerationResult;
import gym.service.mapper.GymMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    private static final Long ID = 1L;
    private static final Long OTHER_ID = 2L;
    private static final Long USER_ID = 10L;
    private static final Long TRAINEE_ID = 5L;
    private static final String USERNAME = "Anna_Lee";
    private static final String OTHER_USERNAME = "Tom_Reed";
    private static final String TRAINEE_USERNAME = "John_Smith";
    private static final String PASSWORD = "secret12345";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, PASSWORD);

    @Mock
    private TrainerRepository trainerRepository;
    @Mock
    private TraineeRepository traineeRepository;
    @Mock
    private TrainingTypeRepository trainingTypeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UsernameGenerator usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private GymMetrics gymMetrics;
    @Mock
    private TrainerService service;

    @BeforeEach
    void setUp() {
        service = new TrainerService(
                trainerRepository,
                traineeRepository,
                trainingTypeRepository,
                userRepository,
                usernameGenerator,
                passwordGenerator,
                authenticationService,
                new GymMapper(),
                gymMetrics);
    }

    private void reject(Credentials credentials, Role role) {
        doThrow(new AuthenticationException("Invalid credentials."))
                .when(authenticationService).requireValidCredentials(credentials, role);
    }

    private static UserEntity user() {
        var user = new UserEntity();
        user.setFirstName("Anna");
        user.setLastName("Lee");
        user.setPassword(PASSWORD);
        user.setActive(true);
        user.setUsername(USERNAME);
        user.setBaseUsername(USERNAME);
        user.setUsernameSuffix(0);
        return user;
    }

    private static TrainerEntity trainer() {
        var user = user();
        user.setId(USER_ID);
        var trainer = new TrainerEntity();
        trainer.setId(ID);
        trainer.setUser(user);
        trainer.setSpecialization(mock(TrainingTypeEntity.class));
        return trainer;
    }

    private static TrainerEntity otherTrainer() {
        var trainer = trainer();
        trainer.setId(OTHER_ID);
        trainer.getUser().setUsername(OTHER_USERNAME);
        return trainer;
    }

    private static TraineeEntity trainee() {
        var user = user();
        user.setFirstName("John");
        user.setLastName("Smith");
        user.setUsername(TRAINEE_USERNAME);
        var trainee = new TraineeEntity();
        trainee.setId(TRAINEE_ID);
        trainee.setUser(user);
        return trainee;
    }

    @Test
    void createTrainer_savesTrainerWithSpecialization_returnsProfileAndCredentials() {
        TrainingTypeEntity crossfit = mock(TrainingTypeEntity.class);

        when(crossfit.getTrainingType()).thenReturn(TrainingType.CROSSFIT);
        when(trainingTypeRepository.findByTrainingType(TrainingType.CROSSFIT)).thenReturn(Optional.of(crossfit));
        var usernameResult = new UsernameGenerationResult(USERNAME, USERNAME, 0);
        when(usernameGenerator.generate("Anna", "Lee")).thenReturn(usernameResult);
        when(passwordGenerator.generate()).thenReturn(PASSWORD);
        when(trainerRepository.save(any())).then(invocation -> {
            TrainerEntity trainer = invocation.getArgument(0);
            trainer.setId(ID);
            return trainer;
        });

        var request = new CreateTrainer("Anna", "Lee", TrainingType.CROSSFIT);
        TrainerRegistration result = service.createTrainer(request);

        var expectedTrainer = new Trainer(ID, USERNAME, "Anna", "Lee", TrainingType.CROSSFIT, List.of());
        assertEquals(new TrainerRegistration(expectedTrainer, CREDENTIALS), result);
        verify(trainerRepository).save(argThat(t -> t.getUser().getUsername().equals(USERNAME)
                && t.getUser().getPassword().equals(PASSWORD)
                && t.getUser().isActive()
                && t.getSpecialization() == crossfit));
        verify(trainingTypeRepository).findByTrainingType(TrainingType.CROSSFIT);
        verify(usernameGenerator).generate("Anna", "Lee");
        verify(passwordGenerator).generate();
        verify(gymMetrics).countRegistration(Role.TRAINER);
        verify(crossfit).getTrainingType();
    }

    @Test
    void createTrainer_usernameTakenConcurrently_throwsCannotRegister() {
        TrainingTypeEntity crossfit = mock(TrainingTypeEntity.class);
        when(trainingTypeRepository.findByTrainingType(TrainingType.CROSSFIT)).thenReturn(Optional.of(crossfit));
        var usernameResult = new UsernameGenerationResult(USERNAME, USERNAME, 0);
        when(usernameGenerator.generate("Anna", "Lee")).thenReturn(usernameResult);
        when(passwordGenerator.generate()).thenReturn(PASSWORD);
        var violation = new DataIntegrityViolationException("uq_users_username");
        when(trainerRepository.save(any())).thenThrow(violation);

        var request = new CreateTrainer("Anna", "Lee", TrainingType.CROSSFIT);
        var exception = assertThrows(CannotRegisterTrainerException.class, () -> service.createTrainer(request));

        assertEquals(violation, exception.getCause());
        verify(trainingTypeRepository).findByTrainingType(TrainingType.CROSSFIT);
        verify(usernameGenerator).generate("Anna", "Lee");
        verify(passwordGenerator).generate();
        verify(trainerRepository).save(any());
        verifyNoInteractions(gymMetrics);
    }

    @Test
    void createTrainer_unknownSpecialization_throwsAndSavesNothing() {
        when(trainingTypeRepository.findByTrainingType(TrainingType.CROSSFIT)).thenReturn(Optional.empty());

        var request = new CreateTrainer("Anna", "Lee", TrainingType.CROSSFIT);
        assertThrows(ProfileNotFoundException.class, () -> service.createTrainer(request));

        verifyNoInteractions(gymMetrics);
        verify(trainingTypeRepository).findByTrainingType(TrainingType.CROSSFIT);
        verifyNoInteractions(trainerRepository, usernameGenerator);
    }

    @Test
    void findByUsername_exists_returnsProfileWithTrainees() {
        var trainer = trainer();
        var specializationMock = trainer.getSpecialization();
        trainer.getTrainees().add(trainee());

        when(specializationMock.getTrainingType()).thenReturn(TrainingType.FITNESS);
        when(trainerRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainer));

        var expectedTrainee = new Trainee(TRAINEE_ID, TRAINEE_USERNAME, "John", "Smith", null, null, null);
        var expectedTrainees = List.of(expectedTrainee);
        var expectedTrainer = new Trainer(ID, USERNAME, "Anna", "Lee", TrainingType.FITNESS, expectedTrainees);
        assertEquals(Optional.of(expectedTrainer), service.findByUsername(CREDENTIALS, USERNAME));
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(trainerRepository).findByUsername(USERNAME);
        verify(specializationMock).getTrainingType();
    }

    @Test
    void findByUsername_invalidCredentials_throwsBeforeLookup() {
        reject(CREDENTIALS, Role.TRAINER);

        assertThrows(AuthenticationException.class, () -> service.findByUsername(CREDENTIALS, USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void changePassword_ownTrainer_updatesPasswordByUserId() {
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer()));

        var request = new ChangePassword("newPassword1");
        service.changePassword(CREDENTIALS, ID, request);

        var inOrder = inOrder(authenticationService, userRepository, trainerRepository);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        inOrder.verify(trainerRepository).findById(ID);
        verify(userRepository).save(argThat(u -> u.getId().equals(USER_ID)
                && u.getUsername().equals(USERNAME)
                && u.getPassword().equals("newPassword1")));
    }

    @Test
    void changePassword_idOfOtherTrainer_throwsAndUpdatesNothing() {
        when(trainerRepository.findById(OTHER_ID)).thenReturn(Optional.of(otherTrainer()));

        var request = new ChangePassword("newPassword1");
        assertThrows(AuthenticationException.class, () -> service.changePassword(CREDENTIALS, OTHER_ID, request));

        verify(userRepository).lockByUsername(USERNAME);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(trainerRepository).findById(OTHER_ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_missingTrainer_throwsProfileNotFound() {
        when(trainerRepository.findById(ID)).thenReturn(Optional.empty());

        var request = new ChangePassword("newPassword1");
        assertThrows(ProfileNotFoundException.class, () -> service.changePassword(CREDENTIALS, ID, request));

        verify(userRepository).lockByUsername(USERNAME);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(trainerRepository).findById(ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_invalidCredentials_throwsBeforeUpdating() {
        reject(CREDENTIALS, Role.TRAINER);

        var request = new ChangePassword("newPassword1");
        assertThrows(AuthenticationException.class, () -> service.changePassword(CREDENTIALS, ID, request));

        verify(userRepository).lockByUsername(USERNAME);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verifyNoInteractions(trainerRepository);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateTrainer_withSpecialization_changesNamesAndSpecialization() {
        var trainer = trainer();
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));
        when(trainerRepository.save(any())).then(returnsFirstArg());

        TrainingTypeEntity crossfit = mock(TrainingTypeEntity.class);
        when(crossfit.getTrainingType()).thenReturn(TrainingType.CROSSFIT);
        when(trainingTypeRepository.findByTrainingType(TrainingType.CROSSFIT)).thenReturn(Optional.of(crossfit));

        var request = new UpdateTrainer("Hanna", "Lee", TrainingType.CROSSFIT);
        Trainer result = service.updateTrainer(CREDENTIALS, ID, request);

        var expectedTrainer = new Trainer(ID, USERNAME, "Hanna", "Lee", TrainingType.CROSSFIT, List.of());
        assertEquals(expectedTrainer, result);
        var inOrder = inOrder(authenticationService, userRepository, trainerRepository);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
        inOrder.verify(trainerRepository).findById(ID);
        verify(trainingTypeRepository).findByTrainingType(TrainingType.CROSSFIT);
        verify(crossfit).getTrainingType();
        verify(trainerRepository).save(argThat(t -> t != trainer
                && t.getId().equals(ID)
                && t.getUser().getId().equals(USER_ID)
                && t.getUser().getFirstName().equals("Hanna")
                && t.getSpecialization() == crossfit));
    }

    @Test
    void updateTrainer_withoutSpecialization_keepsSpecialization() {
        var trainer = trainer();
        var specialization = trainer.getSpecialization();
        when(specialization.getTrainingType()).thenReturn(TrainingType.FITNESS);
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));
        when(trainerRepository.save(any())).then(returnsFirstArg());

        var request = new UpdateTrainer("Anna", "Brown", null);
        Trainer result = service.updateTrainer(CREDENTIALS, ID, request);

        var expectedTrainer = new Trainer(ID, USERNAME, "Anna", "Brown", TrainingType.FITNESS, List.of());
        assertEquals(expectedTrainer, result);
        verifyNoInteractions(trainingTypeRepository);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(userRepository).lockByUsername(USERNAME);
        verify(trainerRepository).findById(ID);
        verify(trainerRepository).save(any());
        verify(specialization).getTrainingType();
    }

    @Test
    void updateTrainer_idOfOtherTrainer_throwsAndChangesNothing() {
        TrainerEntity otherTrainer = otherTrainer();
        when(trainerRepository.findById(OTHER_ID)).thenReturn(Optional.of(otherTrainer));

        var request = new UpdateTrainer("Hanna", "Lee", null);
        assertThrows(AuthenticationException.class, () -> service.updateTrainer(CREDENTIALS, OTHER_ID, request));

        assertEquals("Anna", otherTrainer.getUser().getFirstName());
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(userRepository).lockByUsername(USERNAME);
        verify(trainerRepository).findById(OTHER_ID);
        verifyNoInteractions(trainingTypeRepository);
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void updateTrainer_missingTrainer_throwsProfileNotFound() {
        when(trainerRepository.findById(ID)).thenReturn(Optional.empty());

        var request = new UpdateTrainer("Hanna", "Lee", null);
        assertThrows(ProfileNotFoundException.class, () -> service.updateTrainer(CREDENTIALS, ID, request));
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(userRepository).lockByUsername(USERNAME);
        verify(trainerRepository).findById(ID);
    }

    @Test
    void updateTrainer_invalidCredentials_throwsBeforeTouchingDatabase() {
        reject(CREDENTIALS, Role.TRAINER);

        var request = new UpdateTrainer("Hanna", "Lee", null);
        assertThrows(AuthenticationException.class, () -> service.updateTrainer(CREDENTIALS, ID, request));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verifyNoInteractions(trainerRepository);
        verifyNoInteractions(trainingTypeRepository);
    }

    @Test
    void switchActive_activeUser_deactivates() {
        TrainerEntity trainer = trainer();
        when(trainerRepository.findById(ID)).thenReturn(Optional.of(trainer));

        boolean isActive = service.switchActive(CREDENTIALS, ID);

        assertFalse(isActive);
        assertTrue(trainer.getUser().isActive());
        var inOrder = inOrder(authenticationService, userRepository, trainerRepository);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
        inOrder.verify(trainerRepository).findById(ID);
        verify(userRepository).save(argThat(u -> u.getId().equals(USER_ID)
                && u.getUsername().equals(USERNAME)
                && !u.isActive()));
    }

    @Test
    void switchActive_idOfOtherTrainer_throwsAndChangesNothing() {
        TrainerEntity otherTrainer = otherTrainer();
        when(trainerRepository.findById(OTHER_ID)).thenReturn(Optional.of(otherTrainer));

        assertThrows(AuthenticationException.class, () -> service.switchActive(CREDENTIALS, OTHER_ID));

        assertTrue(otherTrainer.getUser().isActive());
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(userRepository).lockByUsername(USERNAME);
        verify(trainerRepository).findById(OTHER_ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void switchActive_rejectedCredentials_throwsAndChangesNothing() {
        reject(CREDENTIALS, Role.TRAINER);

        assertThrows(AuthenticationException.class, () -> service.switchActive(CREDENTIALS, ID));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void getTrainersNotAssignedToTrainee_traineeExists_returnsMappedTrainers() {
        TraineeEntity trainee = mock(TraineeEntity.class);
        TrainerEntity trainer = trainer();
        var specialization = trainer.getSpecialization();

        when(specialization.getTrainingType()).thenReturn(TrainingType.FITNESS);
        when(traineeRepository.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));
        when(traineeRepository.findTrainersNotAssigned(TRAINEE_USERNAME)).thenReturn(List.of(trainer));

        Trainers result = service.getTrainersNotAssignedToTrainee(CREDENTIALS, TRAINEE_USERNAME);

        var expectedTrainer = new Trainer(ID, USERNAME, "Anna", "Lee", TrainingType.FITNESS, null);
        assertEquals(new Trainers(List.of(expectedTrainer)), result);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(traineeRepository).findByUsername(TRAINEE_USERNAME);
        verify(traineeRepository).findTrainersNotAssigned(TRAINEE_USERNAME);
        verify(specialization).getTrainingType();
    }

    @Test
    void getTrainersNotAssignedToTrainee_unknownTrainee_throwsProfileNotFound() {
        when(traineeRepository.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class,
                () -> service.getTrainersNotAssignedToTrainee(CREDENTIALS, TRAINEE_USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verify(traineeRepository, never()).findTrainersNotAssigned(any());
        verify(traineeRepository).findByUsername(TRAINEE_USERNAME);
    }

    @Test
    void getTrainersNotAssignedToTrainee_invalidCredentials_throwsBeforeTouchingDatabase() {
        reject(CREDENTIALS, Role.TRAINER);

        assertThrows(AuthenticationException.class,
                () -> service.getTrainersNotAssignedToTrainee(CREDENTIALS, TRAINEE_USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINER);
        verifyNoInteractions(trainerRepository);
        verifyNoInteractions(traineeRepository);
    }
}
