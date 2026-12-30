package gym.analytics.controller;

import gym.analytics.configuration.openapi.description.ErrorDescriptions;
import gym.analytics.configuration.openapi.description.OperationDescriptions;
import gym.analytics.dto.request.TrainingEvent;
import gym.analytics.dto.request.TrainingEvents;
import gym.analytics.service.TrainingSummaryService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Training summaries", description = "Monthly training totals per trainer")
@RestController
@RequestMapping("/training-summaries")
public class TrainingSummaryController {
    private final TrainingSummaryService trainingSummaryService;

    public TrainingSummaryController(TrainingSummaryService trainingSummaryService) {
        this.trainingSummaryService = trainingSummaryService;
    }

    @Operation(summary = "Record one training",
            description = OperationDescriptions.RECORD_TRAINING)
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
            description = ErrorDescriptions.SUMMARY_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasAnyRole('TRAINEE', 'TRAINER')")
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public void record(@Valid @RequestBody TrainingEvent request) {
        trainingSummaryService.recordTraining(request);
    }

    @Operation(summary = "Record several trainings",
            description = OperationDescriptions.RECORD_TRAININGS)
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
            description = ErrorDescriptions.SUMMARY_NOT_FOUND,
            content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasAnyRole('TRAINEE', 'TRAINER')")
    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.OK)
    public void recordAll(@Valid @RequestBody TrainingEvents request) {
        trainingSummaryService.recordTrainings(request);
    }
}
