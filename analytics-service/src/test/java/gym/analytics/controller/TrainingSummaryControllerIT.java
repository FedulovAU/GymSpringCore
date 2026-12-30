package gym.analytics.controller;

import gym.analytics.controller.util.ControllerITUtil;
import gym.analytics.controller.util.RawRequestBodyUtil;
import gym.analytics.dto.request.TrainingEvent;
import gym.analytics.dto.request.TrainingEvents;
import gym.analytics.enums.ActionType;
import gym.analytics.integration.ControllerIT;
import gym.analytics.service.TrainingSummaryService;
import gym.analytics.service.exception.SummaryNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(TrainingSummaryController.class)
@MockitoBean(types = TrainingSummaryService.class)
@ControllerIT
class TrainingSummaryControllerIT {

    private final MockMvcTester mockMvc;
    private final JsonMapper jsonMapper;
    private final TrainingSummaryService trainingSummaryService;

    TrainingSummaryControllerIT(
            MockMvcTester mockMvcTester,
            JsonMapper jsonMapper,
            TrainingSummaryService trainingSummaryService) {
        this.mockMvc = mockMvcTester;
        this.jsonMapper = jsonMapper;
        this.trainingSummaryService = trainingSummaryService;
    }

    @Test
    void record_validTrainingEventFromTrainer_returnsOkAndPassesTheEventOn() {
        var trainingEvent = ControllerITUtil.buildTrainingEvent(ActionType.ADD);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/training-summaries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(trainingEvent))
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request).hasStatus(HttpStatus.OK);

        var captor = ArgumentCaptor.forClass(TrainingEvent.class);
        verify(trainingSummaryService).recordTraining(captor.capture());
        assertThat(captor.getValue()).isEqualTo(trainingEvent);
    }

    @Test
    void recordAll_validBatchFromTrainee_returnsOkAndPassesTheBatchOn() {
        var trainingEvents = ControllerITUtil.buildTrainingEvents(ActionType.DELETE);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/training-summaries/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(trainingEvents))
                .with(ControllerITUtil.authenticatedTrainee(1L));

        assertThat(request).hasStatus(HttpStatus.OK);

        var captor = ArgumentCaptor.forClass(TrainingEvents.class);
        verify(trainingSummaryService).recordTrainings(captor.capture());
        assertThat(captor.getValue()).isEqualTo(trainingEvents);
    }

    @Test
    void record_deleteForUnknownTrainer_returnsNotFound() {
        var trainingEvent = ControllerITUtil.buildTrainingEvent(ActionType.DELETE);
        doThrow(new SummaryNotFoundException("No summary is recorded for the trainer."))
                .when(trainingSummaryService).recordTraining(trainingEvent);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/training-summaries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(trainingEvent))
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request).hasStatus(HttpStatus.NOT_FOUND);

        verify(trainingSummaryService).recordTraining(trainingEvent);
    }

    @Test
    void record_withoutToken_returnsUnauthorized() {
        var trainingEvent = ControllerITUtil.buildTrainingEvent(ActionType.ADD);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/training-summaries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(trainingEvent));

        assertThat(request).hasStatus(HttpStatus.UNAUTHORIZED);

        verifyNoInteractions(trainingSummaryService);
    }

    @ParameterizedTest
    @MethodSource("invalidTrainingEvents")
    void record_invalidTrainingEvent_returnsBadRequest(String body) {
        var request = mockMvc.method(HttpMethod.POST)
                .uri("/training-summaries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(trainingSummaryService);
    }

    @ParameterizedTest
    @MethodSource("invalidTrainingEventBatches")
    void recordAll_invalidBatch_returnsBadRequest(String body) {
        var request = mockMvc.method(HttpMethod.POST)
                .uri("/training-summaries/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(ControllerITUtil.authenticatedTrainee(1L));

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(trainingSummaryService);
    }

    private static List<String> invalidTrainingEvents() {
        return RawRequestBodyUtil.buildInvalidTrainingEvents();
    }

    private static List<String> invalidTrainingEventBatches() {
        return RawRequestBodyUtil.buildInvalidTrainingEventBatches();
    }
}
