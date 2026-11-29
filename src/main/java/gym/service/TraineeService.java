package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.UserRepository;
import gym.service.exception.AuthenticationException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.helper.UsernameGenerator;
import gym.service.mapper.GymMapper;
import gym.service.validation.RequestValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
public class TraineeService {
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;
    private final UserRepository userRepository;
    private final UsernameGenerator usernameGenerator;
    private final RequestValidator requestValidator;
    private final GymMapper gymMapper;

    public TraineeService(
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            UserRepository userRepository,
            UsernameGenerator usernameGenerator,
            RequestValidator requestValidator,
            GymMapper gymMapper) {
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.userRepository = userRepository;
        this.usernameGenerator = usernameGenerator;
        this.requestValidator = requestValidator;
        this.gymMapper = gymMapper;
    }

    @Transactional
    public Trainee createTrainee(CreateTrainee request) {
        requestValidator.validateCreateTraineeRequest(request);

        var usernameResult = usernameGenerator.generate(request.firstName(), request.lastName());
        var traineeEntity = gymMapper.toTraineeEntity(request, usernameResult);
        traineeEntity = traineeRepository.save(traineeEntity);

        log.info("createTrainee completed, traineeId={}.", traineeEntity.getId());
        return gymMapper.toTrainee(traineeEntity);
    }

    @Transactional(readOnly = true)
    public boolean matchesCredentials(Credentials credentials) {
        return traineeRepository.matchesCredentials(credentials);
    }

    @Transactional(readOnly = true)
    public Optional<Trainee> findByUsername(Credentials credentials, String username) {
        requireValidCredentials(credentials);

        return traineeRepository.findByUsername(username).map(gymMapper::toTrainee);
    }

    @Transactional
    public void changePassword(Credentials credentials, ChangePassword request) {
        requireValidCredentials(credentials);
        requestValidator.validateChangePasswordRequest(request);

        TraineeEntity trainee = getOwnedTrainee(credentials, request.id());
        var updatedUser = gymMapper.toUpdatedUser(trainee.getUser(), request);
        userRepository.update(updatedUser);
        log.info("changePassword completed, traineeId={}.", trainee.getId());
    }

    @Transactional
    public Trainee updateTrainee(Credentials credentials, UpdateTrainee request) {
        requireValidCredentials(credentials);
        requestValidator.validateUpdateTraineeRequest(request);

        TraineeEntity trainee = getOwnedTrainee(credentials, request.id());
        var updatedTrainee = gymMapper.toUpdatedTrainee(trainee, request);
        updatedTrainee = traineeRepository.update(updatedTrainee);

        log.info("updateTrainee completed, traineeId={}.", updatedTrainee.getId());
        return gymMapper.toTrainee(updatedTrainee);
    }

    @Transactional
    public List<Trainer> updateAssignedTrainers(Credentials credentials, UpdateAssignedTrainers request) {
        requireValidCredentials(credentials);

        TraineeEntity trainee = getOwnedTrainee(credentials, request.traineeId());
        List<TrainerEntity> trainers = trainerRepository.findAllByIds(request.trainerIds());
        if (trainers.size() != request.trainerIds().size()) {
            throw new ProfileNotFoundException("Trainer not found.");
        }

        Set<TrainerEntity> assignedTrainers = trainee.getTrainers();
        // If we assign new collection instance directly,
        // hybernate will delete all existing relations and insert new ones,
        // which is not efficient.
        assignedTrainers.retainAll(trainers);
        assignedTrainers.addAll(trainers);

        log.info("updateAssignedTrainers completed, traineeId={}, trainerIds={}.",
                trainee.getId(), request.trainerIds());
        return trainers.stream()
                .map(gymMapper::toTrainer)
                .toList();
    }

    @Transactional
    public boolean switchActive(Credentials credentials, Long id) {
        requireValidCredentials(credentials);

        TraineeEntity trainee = getOwnedTrainee(credentials, id);
        boolean isActive = !trainee.getUser().isActive();
        var updatedUser = gymMapper.toUpdatedUser(trainee.getUser(), isActive);
        userRepository.update(updatedUser);
        log.info("switchActive completed, traineeId={}, isActive={}.", trainee.getId(), isActive);
        return isActive;
    }

    @Transactional
    public void deleteProfile(Credentials credentials) {
        requireValidCredentials(credentials);

        TraineeEntity trainee = traineeRepository.findByUsername(credentials.username())
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        traineeRepository.delete(trainee);
        log.info("deleteProfile completed, traineeId={}.", trainee.getId());
    }

    private void requireValidCredentials(Credentials credentials) {
        if (!traineeRepository.matchesCredentials(credentials)) {
            throw new AuthenticationException("Invalid trainee credentials.");
        }
    }

    private TraineeEntity getOwnedTrainee(Credentials credentials, Long id) {
        TraineeEntity trainee = traineeRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        if (!trainee.getUser().getUsername().equals(credentials.username())) {
            throw new AuthenticationException("Credentials do not belong to the trainee.");
        }
        return trainee;
    }
}
