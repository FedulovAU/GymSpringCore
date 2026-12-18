package gym.controller;

import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import gym.security.CurrentUserId;
import gym.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Log in and out")
@RestController
@RequestMapping("/auth")
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @Operation(summary = "Log in", description = """
            Returns an access token. `expiresIn` is its lifetime in seconds.

            After ${security.max-failed-attempts} wrong passwords, each within ${security.attempt-window} of the
            previous one, all tokens of the user stop working and the user cannot log in for
            ${security.lock-duration}.""")
    @ApiResponse(
            responseCode = "401",
            description = "The username or password is wrong, or the user is locked or inactive.")
    @SecurityRequirements
    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AccessToken login(@Valid @RequestBody Credentials credentials) {
        return authenticationService.login(credentials);
    }

    @Operation(summary = "Log out", description = """
            Stops all tokens of the user, so it logs the user out on every device. Any valid token works.""")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CurrentUserId long userId) {
        authenticationService.logout(userId);
    }
}
