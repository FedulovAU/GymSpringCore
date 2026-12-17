package gym.service;

import gym.data.TrainerEntity;
import gym.data.TrainingTypeEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateTrainer;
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
import gym.service.mapper.GymMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
public class TrainerService {
    private final TrainerRepository trainerRepository;
    private final TraineeRepository traineeRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;
    private final UsernameGenerator usernameGenerator;
    private final PasswordGenerator passwordGenerator;
    private final AuthenticationService authenticationService;
    private final GymMapper gymMapper;
    private final GymMetrics gymMetrics;

    public TrainerService(
            TrainerRepository trainerRepository,
            TraineeRepository traineeRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository,
            UsernameGenerator usernameGenerator,
            PasswordGenerator passwordGenerator,
            AuthenticationService authenticationService,
            GymMapper gymMapper,
            GymMetrics gymMetrics) {
        this.trainerRepository = trainerRepository;
        this.traineeRepository = traineeRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
        this.usernameGenerator = usernameGenerator;
        this.passwordGenerator = passwordGenerator;
        this.authenticationService = authenticationService;
        this.gymMapper = gymMapper;
        this.gymMetrics = gymMetrics;
    }

    @Retryable(includes = CannotRegisterTrainerException.class, maxRetries = 3, delay = 50, jitter = 25)
    @Transactional
    public TrainerRegistration createTrainer(CreateTrainer request) {
        var notFoundMessage = "Training type '" + request.specialization() + "' not found.";
        TrainingTypeEntity specialization = trainingTypeRepository
                .findByTrainingType(request.specialization())
                .orElseThrow(() -> new ProfileNotFoundException(notFoundMessage));

        var usernameResult = usernameGenerator.generate(request.firstName(), request.lastName());
        String password = passwordGenerator.generate();
        var trainerEntity = gymMapper.toTrainerEntity(request, usernameResult, specialization, password);
        try {
            trainerEntity = trainerRepository.save(trainerEntity);
        } catch (DataIntegrityViolationException exception) {
            throw new CannotRegisterTrainerException("Trainer cannot be registered. Please try again.", exception);
        }

        gymMetrics.countRegistration(Role.TRAINER);
        log.info("createTrainer completed, trainerId={}.", trainerEntity.getId());
        return gymMapper.toTrainerRegistration(trainerEntity);
    }

    @Transactional(readOnly = true)
    public Optional<Trainer> findByUsername(Credentials credentials, String username) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINER);

        return trainerRepository.findByUsername(username).map(gymMapper::toTrainer);
    }

    @Transactional
    public void changePassword(Credentials credentials, Long id, ChangePassword request) {
        userRepository.lockByUsername(credentials.username());
        authenticationService.requireValidCredentials(credentials, Role.TRAINER);

        TrainerEntity trainer = getOwnedTrainer(credentials, id);
        var updatedUser = gymMapper.toUpdatedUser(trainer.getUser(), request);
        userRepository.save(updatedUser);
        log.info("changePassword completed, trainerId={}.", trainer.getId());
    }

    @Transactional
    public Trainer updateTrainer(Credentials credentials, Long id, UpdateTrainer request) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINER);

        userRepository.lockByUsername(credentials.username());
        TrainerEntity trainer = getOwnedTrainer(credentials, id);
        Optional<TrainingTypeEntity> specialization = request.specialization() == null
                ? Optional.empty()
                : trainingTypeRepository.findByTrainingType(request.specialization());

        var updatedTrainer = gymMapper.toUpdatedTrainer(trainer, request, specialization);
        updatedTrainer = trainerRepository.save(updatedTrainer);

        log.info("updateTrainer completed, trainerId={}.", updatedTrainer.getId());
        return gymMapper.toTrainer(updatedTrainer);
    }

    @Transactional
    public boolean switchActive(Credentials credentials, Long id) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINER);

        userRepository.lockByUsername(credentials.username());
        TrainerEntity trainer = getOwnedTrainer(credentials, id);
        boolean isActive = !trainer.getUser().isActive();
        var updatedUser = gymMapper.toUpdatedUser(trainer.getUser(), isActive);
        userRepository.save(updatedUser);
        log.info("switchActive completed, trainerId={}, isActive={}.", trainer.getId(), isActive);
        return isActive;
    }

    @Transactional(readOnly = true)
    public Trainers getTrainersNotAssignedToTrainee(Credentials credentials, String traineeUsername) {
        authenticationService.requireValidCredentials(credentials, Role.TRAINER);

        if (traineeRepository.findByUsername(traineeUsername).isEmpty()) {
            throw new ProfileNotFoundException("Trainee not found.");
        }

        var trainers = traineeRepository.findTrainersNotAssigned(traineeUsername);
        return gymMapper.toTrainers(trainers);
    }

    private TrainerEntity getOwnedTrainer(Credentials credentials, Long id) {
        TrainerEntity trainer = trainerRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
        if (!trainer.getUser().getUsername().equals(credentials.username())) {
            throw new AuthenticationException("Credentials do not belong to the trainer.");
        }
        return trainer;
    }
}
