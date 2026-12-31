package gym.service.helper;

import gym.data.UserEntity;
import gym.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class UsernameGenerator {

    public record UsernameGenerationResult(String username, String baseUsername, int suffix) {}
    private final UserRepository userRepository;

    public UsernameGenerator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UsernameGenerationResult generate(String firstName, String lastName) {
        String baseUsername = firstName + "_" + lastName;
        int suffix = userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(baseUsername)
                .map(UserEntity::getUsernameSuffix)
                .map(max -> max + 1)
                .orElse(0);
        String username = suffix == 0 ? baseUsername : baseUsername + "_" + suffix;
        return new UsernameGenerationResult(username, baseUsername, suffix);
    }
}
