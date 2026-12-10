package gym.controller;

import gym.dto.request.AddTraining;
import gym.dto.request.Credentials;
import gym.dto.response.TrainingTypes;
import gym.enums.Role;
import gym.service.TrainingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/trainings")
public class TrainingController {
    private final TrainingService trainingService;

    public TrainingController(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public void add(Credentials credentials, @Valid @RequestBody AddTraining request) {
        trainingService.addTraining(credentials, request);
    }

    @GetMapping("/training-types")
    @ResponseStatus(HttpStatus.OK)
    public TrainingTypes getTrainingTypes(Credentials credentials) {
        return trainingService.getTrainingTypes(credentials, Role.TRAINEE);
    }
}
