package gym.controller;

import gym.configuration.openapi.description.ErrorDescriptions;
import gym.configuration.openapi.description.OperationDescriptions;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.Trainings;
import gym.security.CurrentUserId;
import gym.security.TrainerAuthChecks;
import gym.service.TrainerService;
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

@Tag(name = "Trainers", description = "Trainer profiles and trainings")
@RestController
@RequestMapping("/trainers")
public class TrainerController {
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final TrainerAuthChecks trainerAuthChecks;

    public TrainerController(
            TrainerService trainerService,
            TrainingService trainingService,
            TrainerAuthChecks trainerAuthChecks) {
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.trainerAuthChecks = trainerAuthChecks;
    }

    @Operation(summary = "Register a trainer",
            description = OperationDescriptions.CREATE_TRAINER)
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
    public Trainer create(@Valid @RequestBody CreateTrainer request) {
        return trainerService.createTrainer(request);
    }


    @Operation(summary = "Get a trainer profile",
            description = "Returns the trainer with the trainees assigned to it. Any trainer token works.")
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
            description = ErrorDescriptions.TRAINER_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINER')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Trainer getProfile(@RequestParam String username) {
        return trainerService.findByUsername(username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
    }

    @Operation(summary = "Update a trainer profile",
            description = OperationDescriptions.UPDATE_TRAINER)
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
            description = ErrorDescriptions.TRAINER_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINER')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Trainer update(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody UpdateTrainer request) {
        trainerAuthChecks.checkOwner(id, userId);
        return trainerService.updateTrainer(userId, id, request);
    }

    @Operation(summary = "Change a trainer password",
            description = OperationDescriptions.CHANGE_TRAINER_PASSWORD)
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
            description = ErrorDescriptions.TRAINER_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINER')")
    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.OK)
    public void changePassword(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody ChangePassword request) {
        trainerAuthChecks.checkOwner(id, userId);
        trainerService.changePassword(userId, id, request);
    }

    @Operation(summary = "Activate or deactivate a trainer",
            description = OperationDescriptions.SWITCH_TRAINER_ACTIVE)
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
            description = ErrorDescriptions.TRAINER_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINER')")
    @PatchMapping("/{id}/switch-active")
    @ResponseStatus(HttpStatus.OK)
    public void switchActive(@CurrentUserId long userId, @PathVariable long id) {
        trainerAuthChecks.checkOwner(id, userId);
        trainerService.switchActive(userId, id);
    }

    @Operation(summary = "Find trainers not assigned to a trainee",
            description = "Returns the active trainers that are not assigned to the trainee. Any trainer token works.")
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
    @PreAuthorize("hasRole('TRAINER')")
    @GetMapping("/not-assigned")
    @ResponseStatus(HttpStatus.OK)
    public Trainers getNotAssignedToTrainee(@RequestParam String traineeUsername) {
        return trainerService.getTrainersNotAssignedToTrainee(traineeUsername);
    }

    @Operation(summary = "Find trainer trainings",
            description = "Any trainer token works. Only `trainerUsername` is required; other fields narrow the result.")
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
    @PreAuthorize("hasRole('TRAINER')")
    @PostMapping("/trainings")
    @ResponseStatus(HttpStatus.OK)
    public Trainings getTrainings(@Valid @RequestBody TrainerTrainingsFilter filter) {
        return trainingService.getTrainerTrainings(filter);
    }
}
