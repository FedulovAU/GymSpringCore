package gym.controller;

import gym.configuration.openapi.ApiDescriptions;
import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import gym.security.CurrentUserId;
import gym.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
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

    @Operation(summary = "Log in",
            description = ApiDescriptions.OPERATION_LOG_IN)
    @ApiResponse(responseCode = "400",
            description = ApiDescriptions.RESPONSE_BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ApiDescriptions.RESPONSE_BAD_CREDENTIALS,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429",
            description = ApiDescriptions.RESPONSE_TOO_MANY_LOGIN_ATTEMPTS,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirements
    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AccessToken login(@Valid @RequestBody Credentials credentials) {
        return authenticationService.login(credentials);
    }

    @Operation(summary = "Log out",
            description = ApiDescriptions.OPERATION_LOG_OUT)
    @ApiResponse(responseCode = "401",
            description = ApiDescriptions.RESPONSE_UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CurrentUserId long userId) {
        authenticationService.logout(userId);
    }
}
