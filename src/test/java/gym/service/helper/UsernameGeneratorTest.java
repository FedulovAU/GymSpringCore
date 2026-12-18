package gym.service.helper;

import gym.data.UserEntity;
import gym.repository.UserRepository;
import gym.service.helper.UsernameGenerator.UsernameGenerationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsernameGeneratorTest {

    private static final String BASE_USERNAME = "John_Smith";

    @Mock
    private UserRepository userRepository;

    private UsernameGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UsernameGenerator(userRepository);
    }

    private static UserEntity user(int usernameSuffix) {
        var user = new UserEntity();
        user.setBaseUsername(BASE_USERNAME);
        user.setUsernameSuffix(usernameSuffix);
        return user;
    }

    @Test
    void generate_newName_usesBaseUsernameWithZeroSuffix() {
        when(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(BASE_USERNAME))
                .thenReturn(Optional.empty());

        UsernameGenerationResult result = generator.generate("John", "Smith");

        var expectedResult = new UsernameGenerationResult("John_Smith", BASE_USERNAME, 0);
        assertEquals(expectedResult, result);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc(BASE_USERNAME);
    }

    @Test
    void generate_baseUsernameTaken_appendsSuffixOne() {
        when(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(BASE_USERNAME))
                .thenReturn(Optional.of(user(0)));

        UsernameGenerationResult result = generator.generate("John", "Smith");

        var expectedResult = new UsernameGenerationResult("John_Smith_1", BASE_USERNAME, 1);
        assertEquals(expectedResult, result);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc(BASE_USERNAME);
    }

    @Test
    void generate_suffixedNameTaken_usesNextSuffix() {
        when(userRepository.findFirstByBaseUsernameOrderByUsernameSuffixDesc(BASE_USERNAME))
                .thenReturn(Optional.of(user(1)));

        UsernameGenerationResult result = generator.generate("John", "Smith");

        var expectedResult = new UsernameGenerationResult("John_Smith_2", BASE_USERNAME, 2);
        assertEquals(expectedResult, result);
        verify(userRepository).findFirstByBaseUsernameOrderByUsernameSuffixDesc(BASE_USERNAME);
    }
}
