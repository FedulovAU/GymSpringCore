package gym.controller;

import gym.dto.request.Credentials;
import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import gym.integration.TestEntities;
import gym.repository.TraineeRepository;
import gym.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static gym.integration.ProblemMatchers.problem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerIT
class AuthenticationControllerIT {

    private static final String USERNAME = "John_Smith";
    private static final String WRONG_PASSWORD = "Wrong12345!";
    private static final String LOGIN_URI = "/auth/login";
    private static final String LOGOUT_URI = "/auth/logout";
    private static final String PROFILE_URI = "/trainees?username=" + USERNAME;
    private static final int MAX_FAILED_ATTEMPTS = 3;

    private final ApiClient apiClient;
    private final TraineeRepository traineeRepository;
    private final UserRepository userRepository;

    AuthenticationControllerIT(
            ApiClient apiClient,
            TraineeRepository traineeRepository,
            UserRepository userRepository) {
        this.apiClient = apiClient;
        this.traineeRepository = traineeRepository;
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        traineeRepository.save(TestEntities.trainee("John", "Smith"));
    }

    @Test
    void login_correctCredentials_returnsAccessToken() throws Exception {
        var credentials = new Credentials(USERNAME, TestEntities.PASSWORD);

        apiClient.send(HttpMethod.POST, LOGIN_URI, credentials)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void login_wrongPassword_returnsUnauthorizedAndRecordsFailure() throws Exception {
        var credentials = new Credentials(USERNAME, WRONG_PASSWORD);

        apiClient.send(HttpMethod.POST, LOGIN_URI, credentials)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-failed"));

        assertEquals(1, userRepository.findByUsername(USERNAME).orElseThrow().getFailedAttempts());
    }

    @Test
    void login_tooManyFailures_locksUserAndRevokesToken() throws Exception {
        var token = apiClient.login(USERNAME);
        apiClient.sendAs(token, HttpMethod.GET, PROFILE_URI).andExpect(status().isOk());
        var wrongCredentials = new Credentials(USERNAME, WRONG_PASSWORD);
        var correctCredentials = new Credentials(USERNAME, TestEntities.PASSWORD);
        for (int attempt = 0; attempt < MAX_FAILED_ATTEMPTS; attempt++) {
            apiClient.send(HttpMethod.POST, LOGIN_URI, wrongCredentials)
                    .andExpect(status().isUnauthorized());
        }

        apiClient.send(HttpMethod.POST, LOGIN_URI, correctCredentials)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-failed"));

        apiClient.sendAs(token, HttpMethod.GET, PROFILE_URI)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-required"));
        assertNotNull(userRepository.findByUsername(USERNAME).orElseThrow().getLockedUntil());
    }

    @Test
    void logout_validToken_revokesToken() throws Exception {
        var token = apiClient.login(USERNAME);
        apiClient.sendAs(token, HttpMethod.GET, PROFILE_URI).andExpect(status().isOk());

        apiClient.sendAs(token, HttpMethod.POST, LOGOUT_URI).andExpect(status().isNoContent());

        apiClient.sendAs(token, HttpMethod.GET, PROFILE_URI)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-required"));
    }

    @Test
    void logout_noToken_returnsUnauthorized() throws Exception {
        apiClient.send(HttpMethod.POST, LOGOUT_URI)
                .andExpect(problem(HttpStatus.UNAUTHORIZED, "authentication-required"))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }
}
