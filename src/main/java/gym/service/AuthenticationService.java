package gym.service;

import gym.dto.request.Credentials;
import gym.enums.Role;
import gym.repository.TraineeRepository;
import gym.repository.TrainerRepository;
import gym.service.exception.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthenticationService {
    private final TraineeRepository traineeRepository;
    private final TrainerRepository trainerRepository;

    public AuthenticationService(TraineeRepository traineeRepository, TrainerRepository trainerRepository) {
        this.traineeRepository = traineeRepository;
        this.trainerRepository = trainerRepository;
    }

    @Transactional(readOnly = true)
    public boolean matchesCredentials(Credentials credentials, Role role) {
        return findCredentials(credentials.username(), role)
                .map(stored -> stored.password().equals(credentials.password()))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public void requireValidCredentials(Credentials credentials, Role role) {
        if (!matchesCredentials(credentials, role)) {
            throw new AuthenticationException("Invalid " + role.name().toLowerCase() + " credentials.");
        }
    }

    private Optional<Credentials> findCredentials(String username, Role role) {
        return switch (role) {
            case TRAINEE -> traineeRepository.findCredentials(username);
            case TRAINER -> trainerRepository.findCredentials(username);
        };
    }
}
