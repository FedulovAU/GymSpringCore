package gym.controller;

import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainee;
import gym.dto.request.Credentials;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.UpdateAssignedTrainers;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.TraineeRegistration;
import gym.dto.response.Trainings;
import gym.service.TraineeService;
import gym.service.TrainingService;
import gym.service.exception.ProfileNotFoundException;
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

@RestController
@RequestMapping("/trainees")
public class TraineeController {
    private final TraineeService traineeService;
    private final TrainingService trainingService;

    public TraineeController(TraineeService traineeService, TrainingService trainingService) {
        this.traineeService = traineeService;
        this.trainingService = trainingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TraineeRegistration create(@Valid @RequestBody CreateTrainee request) {
        return traineeService.createTrainee(request);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Trainee getProfile(Credentials credentials, @RequestParam String username) {
        return traineeService.findByUsername(credentials, username)
                .orElseThrow(() -> new ProfileNotFoundException("Trainee not found."));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Trainee update(
            Credentials credentials,
            @PathVariable long id,
            @Valid @RequestBody UpdateTrainee request) {
        return traineeService.updateTrainee(credentials, id, request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Credentials credentials, @RequestParam String username) {
        traineeService.deleteProfile(credentials, username);
    }

    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.OK)
    public void changePassword(
            Credentials credentials,
            @PathVariable long id,
            @Valid @RequestBody ChangePassword request) {
        traineeService.changePassword(credentials, id, request);
    }

    @PatchMapping("/{id}/trainers")
    @ResponseStatus(HttpStatus.OK)
    public Trainee updateAssignedTrainers(
            Credentials credentials,
            @PathVariable long id,
            @Valid @RequestBody UpdateAssignedTrainers request) {
        return traineeService.updateAssignedTrainers(credentials, id, request);
    }

    @PatchMapping("/{id}/switch-active")
    @ResponseStatus(HttpStatus.OK)
    public void switchActive(Credentials credentials, @PathVariable long id) {
        traineeService.switchActive(credentials, id);
    }

    @PostMapping("/trainings")
    @ResponseStatus(HttpStatus.OK)
    public Trainings getTrainings(
            Credentials credentials,
            @Valid @RequestBody TraineeTrainingsFilter filter) {
        return trainingService.getTraineeTrainings(credentials, filter);
    }
}
