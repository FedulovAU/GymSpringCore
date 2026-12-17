package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.TraineeRegistration;
import gym.dto.response.Trainer;
import gym.enums.TrainingType;
import gym.enums.Role;
import gym.monitoring.GymMetrics;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.UserRepository;
import gym.service.exception.AuthenticationException;
import gym.service.exception.CannotRegisterTraineeException;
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
import static org.mockito.Mockito.doThrow;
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
    private static final String PASSWORD = "secret12345";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, PASSWORD);

    @Mock
    private TraineeRepository traineeRepository;
    @Mock
    private TrainerRepository trainerRepository;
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
    private TraineeService service;

    @BeforeEach
    void setUp() {
        service = new TraineeService(
                traineeRepository,
                trainerRepository,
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
        user.setFirstName("John");
        user.setLastName("Smith");
        user.setPassword(PASSWORD);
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

    @Test
    void createTrainee_savesTraineeWithNewUser_returnsProfileAndCredentials() {
        var usernameResult = new UsernameGenerationResult(USERNAME, USERNAME, 0);
        when(usernameGenerator.generate("John", "Smith")).thenReturn(usernameResult);
        when(passwordGenerator.generate()).thenReturn(PASSWORD);
        when(traineeRepository.save(any())).then(invocation -> {
            TraineeEntity trainee = invocation.getArgument(0);
            trainee.setId(ID);
            return trainee;
        });

        var request = new CreateTrainee("John", "Smith", BIRTH_DATE, "1 Main St");
        TraineeRegistration result = service.createTrainee(request);

        var expectedTrainee = new Trainee(ID, USERNAME, "John", "Smith", BIRTH_DATE, "1 Main St", List.of());
        assertEquals(new TraineeRegistration(expectedTrainee, CREDENTIALS), result);
        verify(traineeRepository).save(argThat(t -> t.getUser().getUsername().equals(USERNAME)
                && t.getUser().getPassword().equals(PASSWORD)
                && t.getUser().isActive()
                && t.getDateOfBirth().equals(BIRTH_DATE)
                && t.getAddress().equals("1 Main St")));
        verify(usernameGenerator).generate("John", "Smith");
        verify(passwordGenerator).generate();
        verify(gymMetrics).countRegistration(Role.TRAINEE);
    }

    @Test
    void createTrainee_usernameTakenConcurrently_throwsCannotRegister() {
        var usernameResult = new UsernameGenerationResult(USERNAME, USERNAME, 0);
        when(usernameGenerator.generate("John", "Smith")).thenReturn(usernameResult);
        when(passwordGenerator.generate()).thenReturn(PASSWORD);
        var violation = new DataIntegrityViolationException("uq_users_username");
        when(traineeRepository.save(any())).thenThrow(violation);

        var request = new CreateTrainee("John", "Smith", BIRTH_DATE, "1 Main St");
        var exception = assertThrows(CannotRegisterTraineeException.class, () -> service.createTrainee(request));

        assertEquals(violation, exception.getCause());
        verify(usernameGenerator).generate("John", "Smith");
        verify(passwordGenerator).generate();
        verify(traineeRepository).save(any());
        verifyNoInteractions(gymMetrics);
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
        assertEquals(Optional.of(expectedTrainee), service.findByUsername(CREDENTIALS, OTHER_USERNAME));
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(traineeRepository).findByUsername(OTHER_USERNAME);
    }

    @Test
    void findByUsername_missing_returnsEmpty() {
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertTrue(service.findByUsername(CREDENTIALS, USERNAME).isEmpty());
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(traineeRepository).findByUsername(USERNAME);
    }

    @Test
    void findByUsername_invalidCredentials_throwsBeforeLookup() {
        reject(CREDENTIALS, Role.TRAINEE);

        assertThrows(AuthenticationException.class, () -> service.findByUsername(CREDENTIALS, USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void changePassword_ownTrainee_updatesPasswordByUserId() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee()));

        var request = new ChangePassword("newPassword1");
        service.changePassword(CREDENTIALS, ID, request);

        var inOrder = inOrder(authenticationService, userRepository, traineeRepository);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        inOrder.verify(traineeRepository).findById(ID);
        verify(userRepository).save(argThat(u -> u.getId().equals(USER_ID)
                && u.getUsername().equals(USERNAME)
                && u.getPassword().equals("newPassword1")));
    }

    @Test
    void changePassword_idOfOtherTrainee_throwsAndUpdatesNothing() {
        when(traineeRepository.findById(OTHER_ID)).thenReturn(Optional.of(otherTrainee()));

        var request = new ChangePassword("newPassword1");
        assertThrows(AuthenticationException.class, () -> service.changePassword(CREDENTIALS, OTHER_ID, request));

        verify(userRepository).lockByUsername(USERNAME);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(traineeRepository).findById(OTHER_ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_missingTrainee_throwsProfileNotFound() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.empty());

        var request = new ChangePassword("newPassword1");
        assertThrows(ProfileNotFoundException.class, () -> service.changePassword(CREDENTIALS, ID, request));

        verify(userRepository).lockByUsername(USERNAME);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(traineeRepository).findById(ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_invalidCredentials_throwsBeforeUpdating() {
        reject(CREDENTIALS, Role.TRAINEE);

        var request = new ChangePassword("newPassword1");
        assertThrows(AuthenticationException.class, () -> service.changePassword(CREDENTIALS, ID, request));

        verify(userRepository).lockByUsername(USERNAME);
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verifyNoInteractions(traineeRepository);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateTrainee_missingAddress_keepsOldAddressAndUsername() {
        TraineeEntity trainee = trainee();
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));
        when(traineeRepository.save(any())).then(returnsFirstArg());
        LocalDate newBirthDate = LocalDate.of(1991, 1, 1);

        var request = new UpdateTrainee("John", "Brown", newBirthDate, null);
        Trainee result = service.updateTrainee(CREDENTIALS, ID, request);

        var expectedTrainee = new Trainee(ID, USERNAME, "John", "Brown", newBirthDate, "1 Main St", List.of());
        assertEquals(expectedTrainee, result);
        var inOrder = inOrder(authenticationService, userRepository, traineeRepository);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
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
        Trainee result = service.updateAssignedTrainers(CREDENTIALS, ID, request);

        assertEquals(Set.of(keptTrainer, addedTrainer), trainee.getTrainers());
        var expectedKept = new Trainer(1L, "Anna_Lee", "John", "Smith", TrainingType.FITNESS, null);
        var expectedAdded = new Trainer(3L, "Leo_Stone", "John", "Smith", TrainingType.FITNESS, null);
        assertEquals(ID, result.id());
        assertEquals(Set.of(expectedKept, expectedAdded), Set.copyOf(result.trainers()));
        var inOrder = inOrder(authenticationService, userRepository, traineeRepository);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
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
                () -> service.updateAssignedTrainers(CREDENTIALS, ID, request));

        assertTrue(trainee.getTrainers().isEmpty());
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(userRepository).lockByUsername(USERNAME);
        verify(traineeRepository).findById(ID);
        verify(trainerRepository).findAllByIds(trainerIds);
    }

    @Test
    void updateTrainee_idOfOtherTrainee_throwsAndChangesNothing() {
        TraineeEntity otherTrainee = otherTrainee();
        when(traineeRepository.findById(OTHER_ID)).thenReturn(Optional.of(otherTrainee));

        var request = new UpdateTrainee("Jack", "Smith", null, null);
        assertThrows(AuthenticationException.class, () -> service.updateTrainee(CREDENTIALS, OTHER_ID, request));

        assertEquals("John", otherTrainee.getUser().getFirstName());
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(userRepository).lockByUsername(USERNAME);
        verify(traineeRepository).findById(OTHER_ID);
        verify(traineeRepository, never()).save(any());
    }

    @Test
    void updateTrainee_missingTrainee_throwsProfileNotFound() {
        when(traineeRepository.findById(ID)).thenReturn(Optional.empty());

        var request = new UpdateTrainee("Jack", "Smith", null, null);
        assertThrows(ProfileNotFoundException.class, () -> service.updateTrainee(CREDENTIALS, ID, request));
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(userRepository).lockByUsername(USERNAME);
        verify(traineeRepository).findById(ID);
    }

    @Test
    void updateTrainee_invalidCredentials_throwsBeforeLookup() {
        reject(CREDENTIALS, Role.TRAINEE);

        var request = new UpdateTrainee("Jack", "Smith", null, null);
        assertThrows(AuthenticationException.class, () -> service.updateTrainee(CREDENTIALS, ID, request));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void switchActive_activeUser_deactivates() {
        TraineeEntity trainee = trainee();
        when(traineeRepository.findById(ID)).thenReturn(Optional.of(trainee));

        boolean isActive = service.switchActive(CREDENTIALS, ID);

        assertFalse(isActive);
        assertTrue(trainee.getUser().isActive());
        var inOrder = inOrder(authenticationService, userRepository, traineeRepository);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
        inOrder.verify(traineeRepository).findById(ID);
        verify(userRepository).save(argThat(u -> u.getId().equals(USER_ID)
                && u.getUsername().equals(USERNAME)
                && !u.isActive()));
    }

    @Test
    void switchActive_idOfOtherTrainee_throwsAndChangesNothing() {
        TraineeEntity otherTrainee = otherTrainee();
        when(traineeRepository.findById(OTHER_ID)).thenReturn(Optional.of(otherTrainee));

        assertThrows(AuthenticationException.class, () -> service.switchActive(CREDENTIALS, OTHER_ID));

        assertTrue(otherTrainee.getUser().isActive());
        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(userRepository).lockByUsername(USERNAME);
        verify(traineeRepository).findById(OTHER_ID);
        verify(userRepository, never()).save(any());
    }

    @Test
    void switchActive_rejectedCredentials_throwsAndChangesNothing() {
        reject(CREDENTIALS, Role.TRAINEE);

        assertThrows(AuthenticationException.class, () -> service.switchActive(CREDENTIALS, ID));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void deleteProfile_exists_deletesTrainee() {
        TraineeEntity trainee = trainee();
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));

        service.deleteProfile(CREDENTIALS, USERNAME);

        var inOrder = inOrder(authenticationService, userRepository, traineeRepository);
        inOrder.verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        inOrder.verify(userRepository).lockByUsername(USERNAME);
        inOrder.verify(traineeRepository).findByUsername(USERNAME);
        verify(traineeRepository).delete(trainee);
    }

    @Test
    void deleteProfile_missing_throwsAndDeletesNothing() {
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> service.deleteProfile(CREDENTIALS, USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verify(userRepository).lockByUsername(USERNAME);
        verify(traineeRepository, never()).delete(any());
        verify(traineeRepository).findByUsername(USERNAME);
    }

    @Test
    void deleteProfile_usernameOfOtherTrainee_throwsAndDeletesNothing() {
        assertThrows(AuthenticationException.class,
                () -> service.deleteProfile(CREDENTIALS, OTHER_USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void deleteProfile_invalidCredentials_throwsAndDeletesNothing() {
        reject(CREDENTIALS, Role.TRAINEE);

        assertThrows(AuthenticationException.class, () -> service.deleteProfile(CREDENTIALS, USERNAME));

        verify(authenticationService).requireValidCredentials(CREDENTIALS, Role.TRAINEE);
        verifyNoInteractions(traineeRepository);
    }
}
