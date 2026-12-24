package gym.service;

import gym.data.TrainerEntity;
import gym.data.TrainingTypeEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.enums.Role;
import gym.monitoring.GymMetrics;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingTypeRepository;
import gym.repository.UserIdView;
import gym.repository.UserRepository;
import gym.service.exception.CannotRegisterTrainerException;
import gym.service.exception.IncorrectCurrentPasswordException;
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
    private final AuthenticationService authenticationService;
    private final UsernameGenerator usernameGenerator;
    private final PasswordGenerator passwordGenerator;
    private final GymMapper gymMapper;
    private final GymMetrics gymMetrics;

    public TrainerService(
            TrainerRepository trainerRepository,
            TraineeRepository traineeRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository,
            AuthenticationService authenticationService,
            UsernameGenerator usernameGenerator,
            PasswordGenerator passwordGenerator,
            GymMapper gymMapper,
            GymMetrics gymMetrics) {
        this.trainerRepository = trainerRepository;
        this.traineeRepository = traineeRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
        this.authenticationService = authenticationService;
        this.usernameGenerator = usernameGenerator;
        this.passwordGenerator = passwordGenerator;
        this.gymMapper = gymMapper;
        this.gymMetrics = gymMetrics;
    }

    @Retryable(includes = CannotRegisterTrainerException.class, maxRetries = 3, delay = 50, jitter = 25)
    @Transactional
    public Trainer createTrainer(CreateTrainer request) {
        var notFoundMessage = "Training type '" + request.specialization() + "' not found.";
        TrainingTypeEntity specialization = trainingTypeRepository
                .findByTrainingType(request.specialization())
                .orElseThrow(() -> new ProfileNotFoundException(notFoundMessage));

        var usernameResult = usernameGenerator.generate(request.firstName(), request.lastName());
        var passwordHash = passwordGenerator.generate();
        var trainerEntity = gymMapper.toTrainerEntity(request, usernameResult, specialization, passwordHash);
        try {
            trainerEntity = trainerRepository.save(trainerEntity);
        } catch (DataIntegrityViolationException exception) {
            throw new CannotRegisterTrainerException("Trainer cannot be registered. Please try again.", exception);
        }

        authenticationService.createState(trainerEntity.getUser().getId());
        gymMetrics.countRegistration(Role.TRAINER);
        log.info("createTrainer completed, trainerId={}.", trainerEntity.getId());
        return gymMapper.toTrainer(trainerEntity);
    }

    @Transactional(readOnly = true)
    public Optional<Trainer> findByUsername(String username) {
        return trainerRepository.findByUsername(username).map(gymMapper::toTrainer);
    }

    @Transactional(readOnly = true)
    public Long getUserId(Long id) {
        return trainerRepository.findUserIdByTrainerId(id)
                .map(UserIdView::getUserId)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
    }

    @Transactional
    public void changePassword(Long userId, Long id, ChangePassword request) {
        userRepository.findLockedById(userId);
        TrainerEntity trainer = trainerRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
        if (!passwordGenerator.matches(request.currentPassword(), trainer.getUser().getPassword())) {
            throw new IncorrectCurrentPasswordException("Current password is incorrect.");
        }

        var passwordHash = passwordGenerator.encode(request.newPassword());
        var updatedUser = gymMapper.toUpdatedUser(trainer.getUser(), passwordHash);
        userRepository.save(updatedUser);
        authenticationService.revokeTokens(trainer.getUser().getId());
        log.info("changePassword completed, trainerId={}.", trainer.getId());
    }

    @Transactional
    public Trainer updateTrainer(Long userId, Long id, UpdateTrainer request) {
        userRepository.findLockedById(userId);
        TrainerEntity trainer = trainerRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
        Optional<TrainingTypeEntity> specialization = request.specialization() == null
                ? Optional.empty()
                : trainingTypeRepository.findByTrainingType(request.specialization());

        var updatedTrainer = gymMapper.toUpdatedTrainer(trainer, request, specialization);
        updatedTrainer = trainerRepository.save(updatedTrainer);

        log.info("updateTrainer completed, trainerId={}.", updatedTrainer.getId());
        return gymMapper.toTrainer(updatedTrainer);
    }

    @Transactional
    public boolean switchActive(Long userId, Long id) {
        userRepository.findLockedById(userId);
        TrainerEntity trainer = trainerRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
        boolean isActive = !trainer.getUser().isActive();
        var updatedUser = gymMapper.toUpdatedUser(trainer.getUser(), isActive);
        userRepository.save(updatedUser);
        authenticationService.revokeTokens(trainer.getUser().getId());
        log.info("switchActive completed, trainerId={}, isActive={}.", trainer.getId(), isActive);
        return isActive;
    }

    @Transactional(readOnly = true)
    public Trainers getTrainersNotAssignedToTrainee(String traineeUsername) {
        if (traineeRepository.findByUsername(traineeUsername).isEmpty()) {
            throw new ProfileNotFoundException("Trainee not found.");
        }

        var trainers = traineeRepository.findTrainersNotAssigned(traineeUsername);
        return gymMapper.toTrainers(trainers);
    }
}
