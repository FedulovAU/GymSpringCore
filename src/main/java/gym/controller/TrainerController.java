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

    @GetMapping
    public Trainer getProfile(Credentials credentials, @RequestParam String username) {
        return trainerService.findByUsername(credentials, username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainer not found."));
    }

    @PutMapping("/{id}")
    public Trainer update(
            Credentials credentials,
            @PathVariable long id,
            @Valid @RequestBody UpdateTrainer request) {
        return trainerService.updateTrainer(credentials, id, request);
    }

    @PatchMapping("/{id}/password")
    public void changePassword(
            Credentials credentials,
            @PathVariable long id,
            @Valid @RequestBody ChangePassword request) {
        trainerService.changePassword(credentials, id, request);
    }

    @PatchMapping("/{id}/switch-active")
    public void switchActive(Credentials credentials, @PathVariable long id) {
        trainerService.switchActive(credentials, id);
    }

    @GetMapping("/not-assigned")
    public List<Trainer> getNotAssignedToTrainee(Credentials credentials, @RequestParam String traineeUsername) {
        return trainerService.getTrainersNotAssignedToTrainee(credentials, traineeUsername);
    }

    @PostMapping("/trainings")
    public List<Training> getTrainings(
            Credentials credentials,
            @Valid @RequestBody TrainerTrainingsFilter filter) {
        return trainingService.getTrainerTrainings(credentials, filter);
    }

    @GetMapping("/training-types")
    public List<TrainingTypeReference> getTrainingTypes(Credentials credentials) {
        return trainingService.getTrainingTypes(credentials, Role.TRAINER);
    }
}
