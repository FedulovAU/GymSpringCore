package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import gym.dto.request.AddTraining;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.CreateTrainer;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.enums.TrainingType;
import gym.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequestValidationTest {

    private static final ValidationConfigurationProperties PROPERTIES =
            new ValidationConfigurationProperties(15, 15, 5, 10, 64);
    private static final LocalDate BIRTH_DATE = LocalDate.of(1990, 5, 17);

    @Mock
    private UserRepository userRepository;
    @Mock
    private HttpServletRequest httpRequest;

    private Validator validator;

    @BeforeEach
    void setUp() {
        var configuration = Validation.byDefaultProvider().configure();
        var defaultFactory = configuration.getDefaultConstraintValidatorFactory();
        var factory = new TestConstraintValidatorFactory(defaultFactory, userRepository, httpRequest);
        validator = configuration.constraintValidatorFactory(factory)
                .buildValidatorFactory()
                .getValidator();
    }

    private Set<String> messages(Object request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    @Test
    void createTrainee_onlyRequiredFields_hasNoViolations() {
        var request = new CreateTrainee("John", "Smith", null, null);

        assertTrue(messages(request).isEmpty());
    }

    @Test
    void createTrainee_nonLetterNameAndTooYoung_reportsBoth() {
        var tooYoung = LocalDate.now().minusYears(2);
        var request = new CreateTrainee("John1", "Smith", tooYoung, null);

        var expected = Set.of("First name must contain only letters.", "Trainee must be at least 5 years old.");
        assertEquals(expected, messages(request));
    }

    @Test
    void createTrainer_missingSpecialization_reportsRequired() {
        var request = new CreateTrainer("Anna", "Lee", null);

        assertEquals(Set.of("Specialization is required."), messages(request));
    }

    @Test
    void updateTrainee_missingNames_reportsRequired() {
        var request = new UpdateTrainee(null, null, BIRTH_DATE, null);

        assertEquals(Set.of("First name is required.", "Last name is required."), messages(request));
    }

    @Test
    void changeTraineePassword_validPassword_hasNoViolations() {
        when(userRepository.findByUsername(null)).thenReturn(Optional.empty());
        var request = new ChangePassword("newPassword1!");

        assertTrue(messages(request).isEmpty());
        verify(userRepository).findByUsername(null);
    }

    @Test
    void changeTraineePassword_tooShort_reportsMinLength() {
        when(userRepository.findByUsername(null)).thenReturn(Optional.empty());
        var request = new ChangePassword("short");

        assertEquals(Set.of("Password must be at least 10 characters long."), messages(request));
        verify(userRepository).findByUsername(null);
    }

    @Test
    void createTrainee_blankAddress_reportsBlank() {
        var request = new CreateTrainee("John", "Smith", null, "  ");

        assertEquals(Set.of("Address must not be blank."), messages(request));
    }

    @Test
    void updateTrainee_presentAddress_hasNoViolations() {
        var request = new UpdateTrainee("John", "Smith", null, "12 Oak St");

        assertTrue(messages(request).isEmpty());
    }

    @Test
    void updateTrainee_blankAddress_reportsBlank() {
        var request = new UpdateTrainee("John", "Smith", null, "");

        assertEquals(Set.of("Address must not be blank."), messages(request));
    }

    @Test
    void updateAssignedTrainers_positiveIds_hasNoViolations() {
        var request = new UpdateAssignedTrainers(Set.of(1L, 3L));

        assertTrue(messages(request).isEmpty());
    }

    @Test
    void updateAssignedTrainers_nullAndZeroIds_reportsBoth() {
        var trainerIds = new HashSet<>(Arrays.asList(null, 0L));
        var request = new UpdateAssignedTrainers(trainerIds);

        var expected = Set.of("Trainer id must not be null.", "Trainer id must be positive.");
        assertEquals(expected, messages(request));
    }

    @Test
    void addTraining_validRequest_hasNoViolations() {
        var nextWeek = LocalDateTime.now().plusWeeks(1);
        var request = new AddTraining(1L, 2L, "Morning WOD", nextWeek, 60);

        assertTrue(messages(request).isEmpty());
    }

    @Test
    void addTraining_tooSoonAndTooShort_reportsBoth() {
        var inFiveMinutes = LocalDateTime.now().plusMinutes(5);
        var request = new AddTraining(1L, 2L, "Morning WOD", inFiveMinutes, 10);

        var expected = Set.of(
                "Training date cannot be scheduled in the past or within 15 minutes from now.",
                "Training duration must be at least 15 minutes.");
        assertEquals(expected, messages(request));
    }

    @Test
    void traineeTrainingsFilter_allFields_hasNoViolations() {
        var request = new TraineeTrainingsFilter(
                "John_Smith", BIRTH_DATE, BIRTH_DATE, "Anna", TrainingType.CROSSFIT);

        assertTrue(messages(request).isEmpty());
    }

    @Test
    void traineeTrainingsFilter_blankUsernameAndBadTrainerName_reportsBoth() {
        var request = new TraineeTrainingsFilter(" ", null, null, "Anna1", null);

        var expected = Set.of("Trainee username is required.", "Trainer name must contain only letters.");
        assertEquals(expected, messages(request));
    }

    @Test
    void trainerTrainingsFilter_onlyUsername_hasNoViolations() {
        var request = new TrainerTrainingsFilter("Anna_Lee", null, null, null);

        assertTrue(messages(request).isEmpty());
    }

    @Test
    void trainerTrainingsFilter_missingUsernameAndBadTraineeName_reportsBoth() {
        var request = new TrainerTrainingsFilter(null, null, null, "John 1");

        var expected = Set.of("Trainer username is required.", "Trainee name must contain only letters.");
        assertEquals(expected, messages(request));
    }

    @Test
    void traineeTrainingsFilter_fromDateAfterToDate_reportsInvalidPeriod() {
        var dayBefore = BIRTH_DATE.minusDays(1);
        var request = new TraineeTrainingsFilter("John_Smith", BIRTH_DATE, dayBefore, null, null);

        assertEquals(Set.of("From date must not be after to date."), messages(request));
    }

    @Test
    void trainerTrainingsFilter_fromDateAfterToDate_reportsInvalidPeriod() {
        var dayBefore = BIRTH_DATE.minusDays(1);
        var request = new TrainerTrainingsFilter("Anna_Lee", BIRTH_DATE, dayBefore, null);

        assertEquals(Set.of("From date must not be after to date."), messages(request));
    }

    private record TestConstraintValidatorFactory(
            ConstraintValidatorFactory defaultFactory,
            UserRepository userRepository,
            HttpServletRequest httpRequest)
            implements ConstraintValidatorFactory {

        @Override
        public <T extends ConstraintValidator<?, ?>> T getInstance(Class<T> key) {
            if (key == EnsureNewPasswordValidator.class) {
                return key.cast(new EnsureNewPasswordValidator(userRepository, httpRequest));
            }
            try {
                return key.getConstructor(ValidationConfigurationProperties.class).newInstance(PROPERTIES);
            } catch (NoSuchMethodException e) {
                return defaultFactory.getInstance(key);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public void releaseInstance(ConstraintValidator<?, ?> instance) {
            defaultFactory.releaseInstance(instance);
        }
    }
}
