package gym.controller;

import gym.dto.request.AddTraining;
import gym.dto.response.TrainingTypes;
import gym.service.TrainingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Trainings", description = "Scheduling and training types")
@RestController
@RequestMapping("/trainings")
public class TrainingController {
    private final TrainingService trainingService;

    public TrainingController(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @Operation(summary = "Add a training", description = """
            Any trainer token works. The training type is the trainer's specialization.

            The training must start at least ${validation.schedule-gap-minutes-min} minutes from now and last
            at least ${validation.training-duration-minutes-min} minutes.""")
    @ApiResponse(responseCode = "404", description = "The trainee or trainer does not exist.")
    @ApiResponse(responseCode = "409", description = """
            The trainee or trainer is inactive, the trainer is not assigned to the trainee,
            or either of them already has a training at an overlapping time.""")
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public void add(@Valid @RequestBody AddTraining request) {
        trainingService.addTraining(request);
    }

    @Operation(summary = "List training types", description = "Any trainee token works.")
    @GetMapping("/training-types")
    @ResponseStatus(HttpStatus.OK)
    public TrainingTypes getTrainingTypes() {
        return trainingService.getTrainingTypes();
    }
}
