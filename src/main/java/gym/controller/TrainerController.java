package gym.controller;

import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.Credentials;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.dto.response.TrainerRegistration;
import gym.dto.response.Training;
import gym.dto.response.TrainingTypeReference;
import gym.enums.Role;
import gym.service.TrainerService;
import gym.service.TrainingService;
import gym.service.exception.ProfileNotFoundException;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/trainers")
public class TrainerController {
    private final TrainerService trainerService;
    private final TrainingService trainingService;

    public TrainerController(TrainerService trainerService, TrainingService trainingService) {
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TrainerRegistration create(@Valid @RequestBody CreateTrainer request) {
        return trainerService.createTrainer(request);
    }

    @GetMapping("/{username}")
    public Trainer getProfile(Credentials credentials, @PathVariable String username) {
        return trainerService.findByUsername(credentials, username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
    }

    @PutMapping
    public Trainer update(Credentials credentials, @Valid @RequestBody UpdateTrainer request) {
        return trainerService.updateTrainer(credentials, request);
    }

    @PutMapping("/password")
    public void changePassword(Credentials credentials, @Valid @RequestBody ChangePassword request) {
        trainerService.changePassword(credentials, request);
    }

    @PatchMapping("/{id}/switch-active")
    public void switchActive(Credentials credentials, @PathVariable long id) {
        trainerService.switchActive(credentials, id);
    }

    @GetMapping("/not-assigned/{traineeUsername}")
    public List<Trainer> getNotAssignedToTrainee(Credentials credentials, @PathVariable String traineeUsername) {
        return trainerService.getTrainersNotAssignedToTrainee(credentials, traineeUsername);
    }

    @GetMapping("/{username}/trainings")
    public List<Training> getTrainings(
            Credentials credentials,
            @PathVariable String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String traineeName) {
        var filter = new TrainerTrainingsFilter(username, fromDate, toDate, traineeName);
        return trainingService.getTrainerTrainings(credentials, filter);
    }

    @GetMapping("/training-types")
    public List<TrainingTypeReference> getTrainingTypes(Credentials credentials) {
        return trainingService.getTrainingTypes(credentials, Role.TRAINER);
    }
}
