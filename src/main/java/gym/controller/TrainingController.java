package gym.controller;

import gym.dto.request.AddTraining;
import gym.dto.request.Credentials;
import gym.service.TrainingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/trainings")
public class TrainingController {
    private final TrainingService trainingService;

    public TrainingController(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @PostMapping
    public void add(Credentials credentials, @Valid @RequestBody AddTraining request) {
        trainingService.addTraining(credentials, request);
    }
}
