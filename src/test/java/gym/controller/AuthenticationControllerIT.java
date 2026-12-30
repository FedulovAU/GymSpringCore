package gym.controller;

import gym.controller.util.RawRequestBodyUtil;
import gym.integration.ControllerIT;
import gym.controller.util.ControllerITUtil;
import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import gym.enums.Role;
import gym.repository.AuthenticationStateRepository;
import gym.security.ActiveTokenValidator;
import gym.security.GymUserDetailsService;
import gym.service.AuthenticationService;
import gym.service.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;


@WebMvcTest(AuthenticationController.class)
@MockitoBean(types = {
        AuthenticationService.class,
        AuthenticationStateRepository.class,
        GymUserDetailsService.class
})
@Import(ActiveTokenValidator.class)
@ControllerIT
public class AuthenticationControllerIT {

    private final MockMvcTester mockMvc;
    private final AuthenticationService authenticationService;
    private final JsonMapper jsonMapper;
    private final JwtEncoder jwtEncoder;
    private final AuthenticationStateRepository authenticationStateRepository;


    public AuthenticationControllerIT(
            MockMvcTester mockMvcTester,
            AuthenticationService authenticationService,
            JsonMapper jsonMapper,
            JwtEncoder jwtEncoder,
            AuthenticationStateRepository authenticationStateRepository) {
        this.mockMvc = mockMvcTester;
        this.authenticationService = authenticationService;
        this.jsonMapper = jsonMapper;
        this.jwtEncoder = jwtEncoder;
        this.authenticationStateRepository = authenticationStateRepository;
    }

    @Test
    void login_validCredentials_returnsAccessToken(){
        var credentials = new Credentials("John_Smith", "Secret123!");
        var fakeToken = new AccessToken("fake-token", "fake-type", 1000L);

        when(authenticationService.login(credentials)).thenReturn(fakeToken);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(credentials));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(AccessToken.class).isEqualTo(fakeToken);

        verify(authenticationService).login(credentials);
    }

    @Test
    void login_invalidCredentials_unauthorizedError(){
        var credentials = new Credentials("John_Smith", "Secret123!");

        doThrow(new InvalidCredentialsException(""))
                .when(authenticationService).login(credentials);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(credentials));

        assertThat(request)
                .hasStatus(HttpStatus.UNAUTHORIZED);

        verify(authenticationService).login(credentials);
    }

    @ParameterizedTest
    @MethodSource("buildInvalidCredentials")
    void login_malformedCredentials_badRequestError(String rawCredentials){
        var request = mockMvc.method(HttpMethod.POST)
                .uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawCredentials);

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(authenticationService);
    }

    @Test
    void logout_validToken_returnsNoContent(){
        long userId = 1L;
        int tokenVersion = 1;

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(userId, tokenVersion, Role.TRAINEE))
                .getTokenValue();

        when(authenticationStateRepository.existsByUserIdAndTokenVersion(userId, tokenVersion))
                .thenReturn(true);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/auth/logout")
                .header("Authorization", "Bearer " + token);

        assertThat(request).hasStatus(HttpStatus.NO_CONTENT);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(userId, tokenVersion);
        verify(authenticationService).logout(userId);
    }

    @Test
    void logout_invalidToken_unauthorizedError(){
        long userId = 1L;
        int tokenVersion = 1;

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(userId, tokenVersion, Role.TRAINEE))
                .getTokenValue();

        when(authenticationStateRepository.existsByUserIdAndTokenVersion(userId, tokenVersion))
                .thenReturn(false);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/auth/logout")
                .header("Authorization", "Bearer " + token);

        assertThat(request).hasStatus(HttpStatus.UNAUTHORIZED);

        verify(authenticationStateRepository).existsByUserIdAndTokenVersion(userId, tokenVersion);
        verifyNoInteractions(authenticationService);
    }

    private static List<String> buildInvalidCredentials(){
        return RawRequestBodyUtil.buildInvalidCredentials();
    }
}
