package gym.controller;

import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.TrainingTypes;
import gym.dto.response.Trainings;
import gym.security.CurrentUserId;
import gym.service.TrainerService;
import gym.service.TrainingService;
import gym.service.exception.ProfileNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    public TrainerController(TrainerService trainerService, TrainingService trainingService) {
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    @Operation(summary = "Register a trainer", description = """
            The username is `FirstName_LastName`, with a numeric suffix if it is taken (`Anna_Lee_1`).
            A random password is generated, but only its hash is stored and the response does not contain it,
            so a newly registered user cannot log in yet.""")
    @ApiResponse(responseCode = "409", description = "Simultaneous registrations with the same name. Try again.")
    @SecurityRequirements
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Trainer create(@Valid @RequestBody CreateTrainer request) {
        return trainerService.createTrainer(request);
    }

    @Operation(summary = "Get a trainer profile", description = """
            Returns the trainer with the trainees assigned to it. Any trainer token works.""")
    @ApiResponse(responseCode = "404", description = "The trainer does not exist.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Trainer getProfile(@RequestParam String username) {
        return trainerService.findByUsername(username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
    }

    @Operation(summary = "Update a trainer profile", description = """
            Needs the token of this trainer. `specialization` keeps its old value when omitted.
            The username does not change.""")
    @ApiResponse(responseCode = "404", description = "The trainer does not exist.")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Trainer update(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody UpdateTrainer request) {
        return trainerService.updateTrainer(userId, id, request);
    }

    @Operation(summary = "Change a trainer password", description = """
            Needs the token of this trainer. All its tokens stop working, so log in again afterwards.

            The new password must be ${validation.password-min-length} to ${validation.password-max-length} characters
            long, contain an uppercase letter, a lowercase letter, a digit and a special character,
            and differ from the old one.""")
    @ApiResponse(
            responseCode = "400",
            description = "The request is malformed or fails validation, or the current password is incorrect.")
    @ApiResponse(responseCode = "404", description = "The trainer does not exist.")
    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.OK)
    public void changePassword(
            @CurrentUserId long userId,
            @PathVariable long id,
            @Valid @RequestBody ChangePassword request) {
        trainerService.changePassword(userId, id, request);
    }

    @Operation(summary = "Activate or deactivate a trainer", description = """
            Needs the token of this trainer. Toggles the active flag. An inactive trainer cannot log in or get
            new trainings, is not listed as available, and its tokens stop working.""")
    @ApiResponse(responseCode = "404", description = "The trainer does not exist.")
    @PatchMapping("/{id}/switch-active")
    @ResponseStatus(HttpStatus.OK)
    public void switchActive(@CurrentUserId long userId, @PathVariable long id) {
        trainerService.switchActive(userId, id);
    }

    @Operation(summary = "Find trainers not assigned to a trainee", description = """
            Returns the active trainers that are not assigned to the trainee. Any trainer token works.""")
    @ApiResponse(responseCode = "404", description = "The trainee does not exist.")
    @GetMapping("/not-assigned")
    @ResponseStatus(HttpStatus.OK)
    public Trainers getNotAssignedToTrainee(@RequestParam String traineeUsername) {
        return trainerService.getTrainersNotAssignedToTrainee(traineeUsername);
    }

    @Operation(summary = "Find trainer trainings", description = """
            Any trainer token works. Only `trainerUsername` is required; other fields narrow the result.""")
    @PostMapping("/trainings")
    @ResponseStatus(HttpStatus.OK)
    public Trainings getTrainings(@Valid @RequestBody TrainerTrainingsFilter filter) {
        return trainingService.getTrainerTrainings(filter);
    }

}
