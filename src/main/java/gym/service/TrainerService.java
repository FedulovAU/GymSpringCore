package gym.service;

import gym.data.TrainerEntity;
import gym.data.TrainingTypeEntity;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.repository.TrainingTypeRepository;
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

@Slf4j
@Service
public class TrainerService {
    private final TrainerRepository trainerRepository;
    private final TraineeRepository traineeRepository;
    private final TrainingTypeRepository trainingTypeRepository;
    private final UserRepository userRepository;
    private final UsernameGenerator usernameGenerator;
    private final RequestValidator requestValidator;
    private final GymMapper gymMapper;

    public TrainerService(
            TrainerRepository trainerRepository,
            TraineeRepository traineeRepository,
            TrainingTypeRepository trainingTypeRepository,
            UserRepository userRepository,
            UsernameGenerator usernameGenerator,
            RequestValidator requestValidator,
            GymMapper gymMapper) {
        this.trainerRepository = trainerRepository;
        this.traineeRepository = traineeRepository;
        this.trainingTypeRepository = trainingTypeRepository;
        this.userRepository = userRepository;
        this.usernameGenerator = usernameGenerator;
        this.requestValidator = requestValidator;
        this.gymMapper = gymMapper;
    }

    @Transactional
    public Trainer createTrainer(CreateTrainer request) {
        requestValidator.validateCreateTrainerRequest(request);

        TrainingTypeEntity specialization = trainingTypeRepository
                .findByType(request.specialization())
                .orElseThrow(() -> new ProfileNotFoundException("Training type '" + request.specialization() + "' not found."));


        var usernameResult = usernameGenerator.generate(request.firstName(), request.lastName());
        var trainerEntity = gymMapper.toTrainerEntity(request, usernameResult, specialization);
        trainerEntity = trainerRepository.save(trainerEntity);

        log.info("createTrainer completed, trainerId={}.", trainerEntity.getId());
        return gymMapper.toTrainer(trainerEntity);
    }

    @Transactional(readOnly = true)
    public boolean matchesCredentials(Credentials credentials) {
        return trainerRepository.matchesCredentials(credentials);
    }

    @Transactional(readOnly = true)
    public Optional<Trainer> findByUsername(Credentials credentials, String username) {
        requireValidCredentials(credentials);

        return trainerRepository.findByUsername(username).map(gymMapper::toTrainer);
    }

    @Transactional
    public void changePassword(Credentials credentials, ChangePassword request) {
        requireValidCredentials(credentials);
        requestValidator.validateChangePasswordRequest(request);

        TrainerEntity trainer = getOwnedTrainer(credentials, request.id());
        var updatedUser = gymMapper.toUpdatedUser(trainer.getUser(), request);
        userRepository.update(updatedUser);
        log.info("changePassword completed, trainerId={}.", trainer.getId());
    }

    @Transactional
    public Trainer updateTrainer(Credentials credentials, UpdateTrainer request) {
        requireValidCredentials(credentials);
        requestValidator.validateUpdateTrainerRequest(request);

        TrainerEntity trainer = getOwnedTrainer(credentials, request.id());
        Optional<TrainingTypeEntity> specialization = request.specialization() == null
                ? Optional.empty()
                : trainingTypeRepository.findByType(request.specialization());

        var updatedTrainer = gymMapper.toUpdatedTrainer(trainer, request, specialization);
        updatedTrainer = trainerRepository.update(updatedTrainer);

        log.info("updateTrainer completed, trainerId={}.", updatedTrainer.getId());
        return gymMapper.toTrainer(updatedTrainer);
    }

    @Transactional
    public boolean switchActive(Credentials credentials, Long id) {
        requireValidCredentials(credentials);

        TrainerEntity trainer = getOwnedTrainer(credentials, id);
        boolean isActive = !trainer.getUser().isActive();
        var updatedUser = gymMapper.toUpdatedUser(trainer.getUser(), isActive);
        userRepository.update(updatedUser);
        log.info("switchActive completed, trainerId={}, isActive={}.", trainer.getId(), isActive);
        return isActive;
    }

    @Transactional(readOnly = true)
    public List<Trainer> getTrainersNotAssignedToTrainee(Credentials credentials, String traineeUsername) {
        requireValidCredentials(credentials);

        if (traineeRepository.findByUsername(traineeUsername).isEmpty()) {
            throw new ProfileNotFoundException("Trainee not found.");
        }

        return traineeRepository.findTrainersNotAssigned(traineeUsername).stream()
                .map(gymMapper::toTrainer)
                .toList();
    }

    private void requireValidCredentials(Credentials credentials) {
        if (!trainerRepository.matchesCredentials(credentials)) {
            throw new AuthenticationException("Invalid trainer credentials.");
        }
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
