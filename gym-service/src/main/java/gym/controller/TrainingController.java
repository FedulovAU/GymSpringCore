package gym.controller;

import gym.configuration.openapi.ApiDescriptions;
import gym.dto.request.AddTraining;
import gym.dto.response.TrainingTypes;
import gym.service.TrainingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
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

    @Operation(summary = "Add a training",
            description = ApiDescriptions.OPERATION_ADD_TRAINING)
    @ApiResponse(responseCode = "400",
            description = ApiDescriptions.RESPONSE_BAD_REQUEST,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = ApiDescriptions.RESPONSE_UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ApiDescriptions.RESPONSE_FORBIDDEN_ROLE,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = ApiDescriptions.RESPONSE_TRAINEE_OR_TRAINER_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = ApiDescriptions.RESPONSE_TRAINING_CONFLICT,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINER')")
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public void add(@Valid @RequestBody AddTraining request) {
        trainingService.addTraining(request);
    }

    @Operation(summary = "List training types",
            description = ApiDescriptions.OPERATION_GET_TRAINING_TYPES)
    @ApiResponse(responseCode = "401",
            description = ApiDescriptions.RESPONSE_UNAUTHORIZED,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403",
            description = ApiDescriptions.RESPONSE_FORBIDDEN_ROLE,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('TRAINEE')")
    @GetMapping("/training-types")
    @ResponseStatus(HttpStatus.OK)
    public TrainingTypes getTrainingTypes() {
        return trainingService.getTrainingTypes();
    }
}
