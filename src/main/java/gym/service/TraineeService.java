package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.TraineeRegistration;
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
import gym.service.mapper.GymMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.resilience.annotation.Retryable;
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
    private final PasswordGenerator passwordGenerator;
    private final AuthenticationService authenticationService;
    private final GymMapper gymMapper;
    private final GymMetrics gymMetrics;

    public TraineeService(
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            UserRepository userRepository,
            UsernameGenerator usernameGenerator,
            PasswordGenerator passwordGenerator,
            AuthenticationService authenticationService,
            GymMapper gymMapper,
            GymMetrics gymMetrics) {
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.userRepository = userRepository;
        this.usernameGenerator = usernameGenerator;
        this.passwordGenerator = passwordGenerator;
        this.authenticationService = authenticationService;
        this.gymMapper = gymMapper;
        this.gymMetrics = gymMetrics;
    }

    @Retryable(includes = CannotRegisterTraineeException.class, maxRetries = 3, delay = 50, jitter = 25)
    @Transactional
    public TraineeRegistration createTrainee(CreateTrainee request) {
        var usernameResult = usernameGenerator.generate(request.firstName(), request.lastName());
        String password = passwordGenerator.generate();
        var traineeEntity = gymMapper.toTraineeEntity(request, usernameResult, password);
        try {
            traineeEntity = traineeRepository.save(traineeEntity);
        } catch (DataIntegrityViolationException exception) {
            throw new CannotRegisterTraineeException("Trainee cannot be registered. Please try again.", exception);
        }

        gymMetrics.countRegistration(Role.TRAINEE);
        log.info("createTrainee completed, traineeId={}.", traineeEntity.getId());
        return gymMapper.toTraineeRegistration(traineeEntity);
    }

    @Transactional(readOnly = true)
    public Optional<Trainee> findByUsername(Credentials credentials, String username) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINEE);

        return traineeRepository.findByUsername(username).map(gymMapper::toTrainee);
    }

    @Transactional
    public void changePassword(Credentials credentials, Long id, ChangePassword request) {
        userRepository.lockByUsername(credentials.username());
        authenticationService.requireValidCredentials(credentials, Role.TRAINEE);

        TraineeEntity trainee = getOwnedTrainee(credentials, id);
        var updatedUser = gymMapper.toUpdatedUser(trainee.getUser(), request);
        userRepository.save(updatedUser);
        log.info("changePassword completed, traineeId={}.", trainee.getId());
    }

    @Transactional
    public Trainee updateTrainee(Credentials credentials, Long id, UpdateTrainee request) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINEE);

        userRepository.lockByUsername(credentials.username());
        TraineeEntity trainee = getOwnedTrainee(credentials, id);
        var updatedTrainee = gymMapper.toUpdatedTrainee(trainee, request);
        updatedTrainee = traineeRepository.save(updatedTrainee);

        log.info("updateTrainee completed, traineeId={}.", updatedTrainee.getId());
        return gymMapper.toTrainee(updatedTrainee);
    }

    @Transactional
    public Trainee updateAssignedTrainers(Credentials credentials, Long id, UpdateAssignedTrainers request) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINEE);

        userRepository.lockByUsername(credentials.username());
        TraineeEntity trainee = getOwnedTrainee(credentials, id);
        List<TrainerEntity> trainers = trainerRepository.findAllByIds(request.trainerIds());
        if (trainers.size() != request.trainerIds().size()) {
            throw new ProfileNotFoundException("Trainer not found.");
        }

        Set<TrainerEntity> assignedTrainers = trainee.getTrainers();
        // If we assign new collection instance directly,
        // hibernate will delete all existing relations and insert new ones,
        // which is not efficient.
        assignedTrainers.retainAll(trainers);
        assignedTrainers.addAll(trainers);

        log.info("updateAssignedTrainers completed, traineeId={}, trainerIds={}.",
                trainee.getId(), request.trainerIds());
        return gymMapper.toTrainee(trainee);
    }

    @Transactional
    public boolean switchActive(Credentials credentials, Long id) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINEE);

        userRepository.lockByUsername(credentials.username());
        TraineeEntity trainee = getOwnedTrainee(credentials, id);
        boolean isActive = !trainee.getUser().isActive();
        var updatedUser = gymMapper.toUpdatedUser(trainee.getUser(), isActive);
        userRepository.save(updatedUser);
        log.info("switchActive completed, traineeId={}, isActive={}.", trainee.getId(), isActive);
        return isActive;
    }

    @Transactional
    public void deleteProfile(Credentials credentials, String username) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINEE);
        if (!username.equals(credentials.username())) {
            throw new AuthenticationException("Credentials do not belong to the trainee.");
        }

        userRepository.lockByUsername(credentials.username());
        TraineeEntity trainee = traineeRepository.findByUsername(username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        traineeRepository.delete(trainee);
        log.info("deleteProfile completed, traineeId={}.", trainee.getId());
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
