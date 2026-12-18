package gym.controller;

import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.Trainings;
import gym.security.CurrentUserId;
import gym.service.TraineeService;
import gym.service.TrainingService;
import gym.service.exception.ProfileNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    public TraineeController(TraineeService traineeService, TrainingService trainingService) {
        this.traineeService = traineeService;
        this.trainingService = trainingService;
    }

    @Operation(summary = "Register a trainee", description = """
            The username is `FirstName_LastName`, with a numeric suffix if it is taken (`John_Smith_1`).
            A random password is generated, but only its hash is stored and the response does not contain it,
            so a newly registered user cannot log in yet.

            The trainee must be at least ${validation.min-trainee-age} years old when `dateOfBirth` is present.""")
    @ApiResponse(responseCode = "409", description = "Simultaneous registrations with the same name. Try again.")
    @SecurityRequirements
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Trainee create(@Valid @RequestBody CreateTrainee request) {
        return traineeService.createTrainee(request);
    }

    @Operation(summary = "Get a trainee profile", description = """
            Returns the trainee with the assigned trainers. Any trainee token works.""")
    @ApiResponse(responseCode = "404", description = "The trainee does not exist.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Trainee getProfile(@RequestParam String username) {
        return traineeService.findByUsername(username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
    }

    @Operation(summary = "Update a trainee profile", description = """
            Needs the token of this trainee. `dateOfBirth` and `address` keep their old values when omitted.
            The username does not change.

            The trainee must be at least ${validation.min-trainee-age} years old when `dateOfBirth` is present.""")
    @ApiResponse(responseCode = "404", description = "The trainee does not exist.")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Trainee update(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody UpdateTrainee request) {
        return traineeService.updateTrainee(userId, id, request);
    }

    @Operation(summary = "Delete a trainee profile", description = """
            Needs the token of this trainee. Also deletes its trainings and trainer assignments.""")
    @ApiResponse(responseCode = "404", description = "The trainee does not exist.")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId long userId, @RequestParam String username) {
        traineeService.deleteProfile(userId, username);
    }

    @Operation(summary = "Change a trainee password", description = """
            Needs the token of this trainee. All its tokens stop working, so log in again afterwards.

            The new password must be ${validation.password-min-length} to ${validation.password-max-length} characters
            long, contain an uppercase letter, a lowercase letter, a digit and a special character,
            and differ from the old one.""")
    @ApiResponse(
            responseCode = "400",
            description = "The request is malformed or fails validation, or the current password is incorrect.")
    @ApiResponse(responseCode = "404", description = "The trainee does not exist.")
    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.OK)
    public void changePassword(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody ChangePassword request) {
        traineeService.changePassword(userId, id, request);
    }

    @Operation(summary = "Update assigned trainers", description = """
            Needs the token of this trainee. Replaces the assigned trainers with `trainerIds`.
            An empty list removes all trainers. Returns the updated trainee.""")
    @ApiResponse(responseCode = "404", description = "The trainee or one of the trainers does not exist.")
    @PatchMapping("/{id}/trainers")
    @ResponseStatus(HttpStatus.OK)
    public Trainee updateAssignedTrainers(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody UpdateAssignedTrainers request) {
        return traineeService.updateAssignedTrainers(userId, id, request);
    }

    @Operation(summary = "Activate or deactivate a trainee", description = """
            Needs the token of this trainee. Toggles the active flag.
            An inactive trainee cannot log in or get new trainings, and its tokens stop working.""")
    @ApiResponse(responseCode = "404", description = "The trainee does not exist.")
    @PatchMapping("/{id}/switch-active")
    @ResponseStatus(HttpStatus.OK)
    public void switchActive(@CurrentUserId long userId, @PathVariable long id) {
        traineeService.switchActive(userId, id);
    }

    @Operation(summary = "Find trainee trainings", description = """
            Any trainee token works. Only `traineeUsername` is required; other fields narrow the result.""")
    @PostMapping("/trainings")
    @ResponseStatus(HttpStatus.OK)
    public Trainings getTrainings(@Valid @RequestBody TraineeTrainingsFilter filter) {
        return trainingService.getTraineeTrainings(filter);
    }
}
