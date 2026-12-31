package gym.service;

import gym.client.AnalyticsClient;
import gym.client.AnalyticsClientConfiguration;
import gym.client.dto.TrainingEvent;
import gym.client.dto.TrainingEvents;
import gym.client.enums.ActionType;
import gym.service.event.TrainingAddedEvent;
import gym.service.event.TrainingsDeletedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingSummaryReporterTest {
    private static final String TOKEN = "access-token";
    private static final String TRACE_ID = "11111111-2222-3333-4444-555555555555";

    @Mock
    private AnalyticsClient analyticsClient;
    @Mock
    private CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    @Mock
    private CircuitBreaker circuitBreaker;

    private TrainingSummaryReporter reporter;

    @BeforeEach
    void setUp() {
        reporter = new TrainingSummaryReporter(analyticsClient, circuitBreakerFactory);
    }

    private static TrainingEvent trainingEvent(ActionType actionType) {
        return new TrainingEvent(
                "Anna_Lee",
                "Anna",
                "Lee",
                true,
                LocalDateTime.of(2030, 1, 15, 18, 0),
                45,
                actionType);
    }

    private void runsTheCall() {
        when(circuitBreakerFactory.create(AnalyticsClientConfiguration.ANALYTICS_GROUP)).thenReturn(circuitBreaker);
        when(circuitBreaker.run(any(), any())).then(invocation -> {
            Supplier<?> call = invocation.getArgument(0);
            return call.get();
        });
    }

    private void runsTheFallback(Throwable cause) {
        when(circuitBreakerFactory.create(AnalyticsClientConfiguration.ANALYTICS_GROUP)).thenReturn(circuitBreaker);
        when(circuitBreaker.run(any(), any())).then(invocation -> {
            Function<Throwable, ?> fallback = invocation.getArgument(1);
            return fallback.apply(cause);
        });
    }

    @Test
    void onTrainingAdded_analyticsAvailable_sendsTheTrainingThroughTheCircuitBreaker() {
        runsTheCall();
        var training = trainingEvent(ActionType.ADD);

        reporter.onTrainingAdded(new TrainingAddedEvent(TOKEN, TRACE_ID, training));

        verify(circuitBreakerFactory).create(AnalyticsClientConfiguration.ANALYTICS_GROUP);
        verify(circuitBreaker).run(any(), any());
        verify(analyticsClient).recordTraining("Bearer " + TOKEN, TRACE_ID, training);
    }

    @Test
    void onTrainingAdded_analyticsFails_fallsBackWithoutRethrowing() {
        runsTheFallback(new IllegalStateException("Analytics service is unreachable."));
        var training = trainingEvent(ActionType.ADD);
        var event = new TrainingAddedEvent(TOKEN, TRACE_ID, training);

        assertDoesNotThrow(() -> reporter.onTrainingAdded(event));

        verify(circuitBreakerFactory).create(AnalyticsClientConfiguration.ANALYTICS_GROUP);
        verify(circuitBreaker).run(any(), any());
        verifyNoInteractions(analyticsClient);
    }

    @Test
    void onTrainingsDeleted_analyticsAvailable_sendsTheWholeBatch() {
        runsTheCall();
        var trainings = new TrainingEvents(List.of(trainingEvent(ActionType.DELETE)));

        reporter.onTrainingsDeleted(new TrainingsDeletedEvent(TOKEN, TRACE_ID, trainings));

        verify(circuitBreakerFactory).create(AnalyticsClientConfiguration.ANALYTICS_GROUP);
        verify(circuitBreaker).run(any(), any());
        verify(analyticsClient).recordTrainings("Bearer " + TOKEN, TRACE_ID, trainings);
    }
}
