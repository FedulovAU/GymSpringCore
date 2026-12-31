package gym.controller;

import gym.configuration.filters.TraceId;
import gym.configuration.openapi.description.ErrorDescriptions;
import gym.configuration.openapi.description.OperationDescriptions;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.Trainings;
import gym.security.CurrentUserId;
import gym.security.TraineeAuthChecks;
import gym.service.TraineeService;
import gym.service.TrainingService;
import gym.service.exception.ProfileNotFoundException;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Trainees", description = "Trainee profiles, their trainers and trainings")
@RestController
@RequestMapping("/trainees")
public class TraineeController {
    private final TraineeService traineeService;
    private final TrainingService trainingService;
    private final TraineeAuthChecks traineeAuthChecks;

    public TraineeController(
            TraineeService traineeService,
            TrainingService trainingService,
            TraineeAuthChecks traineeAuthChecks) {
        this.traineeService = traineeService;
        this.trainingService = trainingService;
        this.traineeAuthChecks = traineeAuthChecks;
    }

    @Operation(summary = "Register a trainee",
            description = OperationDescriptions.CREATE_TRAINEE)
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = ErrorDescriptions.REGISTRATION_CONFLICT,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirements
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Trainee create(@Valid @RequestBody CreateTrainee request) {
        return traineeService.createTrainee(request);
    }

    @Operation(summary = "Get a trainee profile",
            description = "Returns the trainee with the assigned trainers. Any trainee token works.")
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_ROLE,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = ErrorDescriptions.TRAINEE_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Trainee getProfile(@RequestParam String username) {
        return traineeService.findByUsername(username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
    }

    @Operation(summary = "Update a trainee profile",
            description = OperationDescriptions.UPDATE_TRAINEE)
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_OWNER,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = ErrorDescriptions.TRAINEE_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Trainee update(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody UpdateTrainee request) {
        traineeAuthChecks.checkOwner(id, userId);
        return traineeService.updateTrainee(userId, id, request);
    }

    @Operation(summary = "Delete a trainee profile",
            description = "Needs the token of this trainee. Also deletes its trainings and trainer assignments.")
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_OWNER,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = ErrorDescriptions.TRAINEE_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt,
            @TraceId String traceId,
            @CurrentUserId long userId,
            @RequestParam String username) {
        traineeAuthChecks.checkOwnerByUsername(username, userId);
        traineeService.deleteProfile(jwt.getTokenValue(), traceId, userId, username);
    }

    @Operation(summary = "Change a trainee password",
            description = OperationDescriptions.CHANGE_TRAINEE_PASSWORD)
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST_OR_PASSWORD,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_OWNER,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = ErrorDescriptions.TRAINEE_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.OK)
    public void changePassword(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody ChangePassword request) {
        traineeAuthChecks.checkOwner(id, userId);
        traineeService.changePassword(userId, id, request);
    }

    @Operation(summary = "Update assigned trainers",
            description = OperationDescriptions.UPDATE_ASSIGNED_TRAINERS)
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_OWNER,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = "The trainee or one of the trainers does not exist.",
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @PatchMapping("/{id}/trainers")
    @ResponseStatus(HttpStatus.OK)
    public Trainee updateAssignedTrainers(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody UpdateAssignedTrainers request) {
        traineeAuthChecks.checkOwner(id, userId);
        return traineeService.updateAssignedTrainers(userId, id, request);
    }

    @Operation(summary = "Activate or deactivate a trainee",
            description = OperationDescriptions.SWITCH_TRAINEE_ACTIVE)
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_OWNER,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = ErrorDescriptions.TRAINEE_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @PatchMapping("/{id}/switch-active")
    @ResponseStatus(HttpStatus.OK)
    public void switchActive(@CurrentUserId long userId, @PathVariable long id) {
        traineeAuthChecks.checkOwner(id, userId);
        traineeService.switchActive(userId, id);
    }

    @Operation(summary = "Find trainee trainings",
            description = "Any trainee token works. Only `traineeUsername` is required; other fields narrow the result.")
    @ApiResponse(responseCode = "400",
            description = ErrorDescriptions.BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ErrorDescriptions.UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ErrorDescriptions.FORBIDDEN_ROLE,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @PostMapping("/trainings")
    @ResponseStatus(HttpStatus.OK)
    public Trainings getTrainings(@Valid @RequestBody TraineeTrainingsFilter filter) {
        return trainingService.getTraineeTrainings(filter);
    }
}
