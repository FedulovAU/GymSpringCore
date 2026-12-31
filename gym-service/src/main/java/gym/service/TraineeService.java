package gym.service;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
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
import gym.service.mapper.AnalyticsEventMapper;
import gym.service.mapper.GymMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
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
    private final AuthenticationService authenticationService;
    private final UsernameGenerator usernameGenerator;
    private final PasswordGenerator passwordGenerator;
    private final GymMapper gymMapper;
    private final GymMetrics gymMetrics;
    private final AnalyticsEventMapper analyticsEventMapper;
    private final ApplicationEventPublisher eventPublisher;

    public TraineeService(
            TraineeRepository traineeRepository,
            TrainerRepository trainerRepository,
            UserRepository userRepository,
            AuthenticationService authenticationService,
            UsernameGenerator usernameGenerator,
            PasswordGenerator passwordGenerator,
            GymMapper gymMapper,
            GymMetrics gymMetrics,
            AnalyticsEventMapper analyticsEventMapper,
            ApplicationEventPublisher eventPublisher) {
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
        this.userRepository = userRepository;
        this.authenticationService = authenticationService;
        this.usernameGenerator = usernameGenerator;
        this.passwordGenerator = passwordGenerator;
        this.gymMapper = gymMapper;
        this.gymMetrics = gymMetrics;
        this.analyticsEventMapper = analyticsEventMapper;
        this.eventPublisher = eventPublisher;
    }

    @Retryable(includes = CannotRegisterTraineeException.class, maxRetries = 3, delay = 50, jitter = 25)
    @Transactional
    public Trainee createTrainee(CreateTrainee request) {
        var usernameResult = usernameGenerator.generate(request.firstName(), request.lastName());
        var passwordHash = passwordGenerator.generate();
        var traineeEntity = gymMapper.toTraineeEntity(request, usernameResult, passwordHash);
        try {
            traineeEntity = traineeRepository.save(traineeEntity);
        } catch (DataIntegrityViolationException exception) {
            throw new CannotRegisterTraineeException("Trainee cannot be registered. Please try again.", exception);
        }

        authenticationService.createState(traineeEntity.getUser().getId());
        gymMetrics.countRegistration(Role.TRAINEE);
        log.info("createTrainee completed, traineeId={}.", traineeEntity.getId());
        return gymMapper.toTrainee(traineeEntity);
    }

    @Transactional(readOnly = true)
    public Optional<Trainee> findByUsername(String username) {
        return traineeRepository.findByUsername(username).map(gymMapper::toTrainee);
    }

    @Transactional(readOnly = true)
    public Long getUserId(Long id) {
        return traineeRepository.findUserIdByTraineeId(id)
                .map(UserIdView::getUserId)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
    }

    @Transactional(readOnly = true)
    public Long getUserIdByUsername(String username) {
        return traineeRepository.findByUsername(username)
                .map(trainee -> trainee.getUser().getId())
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
    }

    @Transactional
    public void changePassword(Long userId, Long id, ChangePassword request) {
        userRepository.findLockedById(userId);
        TraineeEntity trainee = traineeRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        if (!passwordGenerator.matches(request.currentPassword(), trainee.getUser().getPassword())) {
            throw new IncorrectCurrentPasswordException("Current password is incorrect.");
        }

        var passwordHash = passwordGenerator.encode(request.newPassword());
        var updatedUser = gymMapper.toUpdatedUser(trainee.getUser(), passwordHash);
        userRepository.save(updatedUser);
        authenticationService.revokeTokens(trainee.getUser().getId());
        log.info("changePassword completed, traineeId={}.", trainee.getId());
    }

    @Transactional
    public Trainee updateTrainee(Long userId, Long id, UpdateTrainee request) {
        userRepository.findLockedById(userId);
        TraineeEntity trainee = traineeRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        var updatedTrainee = gymMapper.toUpdatedTrainee(trainee, request);
        updatedTrainee = traineeRepository.save(updatedTrainee);

        log.info("updateTrainee completed, traineeId={}.", updatedTrainee.getId());
        return gymMapper.toTrainee(updatedTrainee);
    }

    @Transactional
    public Trainee updateAssignedTrainers(Long userId, Long id, UpdateAssignedTrainers request) {
        userRepository.findLockedById(userId);
        TraineeEntity trainee = traineeRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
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
    public boolean switchActive(Long userId, Long id) {
        userRepository.findLockedById(userId);
        TraineeEntity trainee = traineeRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
        boolean isActive = !trainee.getUser().isActive();
        var updatedUser = gymMapper.toUpdatedUser(trainee.getUser(), isActive);
        userRepository.save(updatedUser);
        authenticationService.revokeTokens(trainee.getUser().getId());
        log.info("switchActive completed, traineeId={}, isActive={}.", trainee.getId(), isActive);
        return isActive;
    }

    @Transactional
    public void deleteProfile(String accessToken, String traceId, Long userId, String username) {
        userRepository.findLockedById(userId);
        TraineeEntity trainee = traineeRepository.findByUsername(username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));

        var deletedTrainings = analyticsEventMapper.toDeletedTrainingEvents(trainee.getTrainings());
        traineeRepository.delete(trainee);
        authenticationService.deleteState(trainee.getUser().getId());

        if (!deletedTrainings.trainings().isEmpty()) {
            eventPublisher.publishEvent(new TrainingsDeletedEvent(accessToken, traceId, deletedTrainings));
        }

        log.info("deleteProfile completed, traineeId={}.", trainee.getId());
    }
}
