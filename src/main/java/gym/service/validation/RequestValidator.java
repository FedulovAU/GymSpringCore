package gym.service.validation;

import gym.dto.request.AddTraining;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.CreateTrainer;
import gym.dto.request.UpdateTrainee;
import gym.dto.request.UpdateTrainer;
import gym.service.exception.ValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class RequestValidator {
    private static final String NAME_PATTERN = "\\p{L}+";

    @Value("${trainingDurationMinutesMin}")
    private int trainingDurationMinutesMin;

    @Value("${scheduleGapMinutesMin}")
    private int scheduleGapMinutesMin;

    @Value("${minTraineeAge}")
    private int minTraineeAge;

    @Value("${passwordMinLength}")
    private int passwordMinLength;

    public void validateCreateTraineeRequest(CreateTrainee request) {
        validateRequiredName(request.firstName(), "First name");
        validateRequiredName(request.lastName(), "Last name");
        validateDateOfBirth(request.dateOfBirth());
    }

    public void validateUpdateTraineeRequest(UpdateTrainee request) {
        validateOptionalName(request.firstName(), "First name");
        validateOptionalName(request.lastName(), "Last name");
        validateDateOfBirth(request.dateOfBirth());
    }

    public void validateCreateTrainerRequest(CreateTrainer request) {
        validateRequiredName(request.firstName(), "First name");
        validateRequiredName(request.lastName(), "Last name");
        if (request.specialization() == null) {
            throw new ValidationException("Specialization is required.");
        }
    }

    public void validateUpdateTrainerRequest(UpdateTrainer request) {
        validateOptionalName(request.firstName(), "First name");
        validateOptionalName(request.lastName(), "Last name");
    }

    public void validateChangePasswordRequest(ChangePassword request) {
        validatePassword(request.newPassword());
    }

    public void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password must not be blank.");
        }

        if(password.length() < passwordMinLength) {
            throw new ValidationException("Password must be at least " + passwordMinLength + " characters long.");
        }
    }

    public void validateAddTrainingRequest(AddTraining request) {
        validateRequiredId(request.traineeId(), "Trainee userId");
        validateRequiredId(request.trainerId(), "Trainer userId");

        if (request.trainingName() == null || request.trainingName().isBlank()) {
            throw new ValidationException("Training name must not be blank.");
        }

        if (request.trainingDate().isBefore(LocalDateTime.now().plusMinutes(scheduleGapMinutesMin))) {
            throw new ValidationException("Training date cannot be scheduled in the past or within "
                    + scheduleGapMinutesMin + " minutes from now.");
        }

        if (request.trainingDurationMinutes() < trainingDurationMinutesMin) {
            throw new ValidationException("Training duration must be at least " + trainingDurationMinutesMin + " minutes.");
        }
    }

    private void validateDateOfBirth(LocalDate dateOfBirth) {
        if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now().minusYears(minTraineeAge))) {
            throw new ValidationException("Trainee must be at least " + minTraineeAge + " years old.");
        }
    }

    private static void validateRequiredId(Long id, String fieldName) {
        if (id == null) {
            throw new ValidationException(fieldName + " is required.");
        }
    }

    private static void validateRequiredName(String name, String fieldName) {
        if (name == null || !name.matches(NAME_PATTERN)) {
            throw new ValidationException(fieldName + " is required and must contain only letters.");
        }
    }

    private static void validateOptionalName(String name, String fieldName) {
        if (name != null && !name.matches(NAME_PATTERN)) {
            throw new ValidationException(fieldName + " must contain only letters.");
        }
    }
}
