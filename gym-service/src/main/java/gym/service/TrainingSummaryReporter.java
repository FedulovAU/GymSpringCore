package gym.service;

import gym.client.AnalyticsClient;
import gym.client.AnalyticsClientConfiguration;
import gym.configuration.filters.TraceIdFilter;
import gym.service.event.TrainingAddedEvent;
import gym.service.event.TrainingsDeletedEvent;
import gym.service.exception.AnalyticsUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class TrainingSummaryReporter {
    private final AnalyticsClient analyticsClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public TrainingSummaryReporter(
            AnalyticsClient analyticsClient,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.analyticsClient = analyticsClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTrainingAdded(TrainingAddedEvent event) {
        report("onTrainingAdded",
                event.traceId(),
                () -> analyticsClient.recordTraining(
                        "Bearer " + event.accessToken(),
                        event.traceId(),
                        event.training()
                )
        );
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTrainingsDeleted(TrainingsDeletedEvent event) {
        report("onTrainingsDeleted",
                event.traceId(),
                () -> analyticsClient.recordTrainings(
                        "Bearer " + event.accessToken(),
                        event.traceId(),
                        event.trainings()
                )
        );
    }

    private void report(String operation, String traceId, Runnable call) {
        MDC.put(TraceIdFilter.TRACE_ID_MDC_KEY, traceId);
        try {
            circuitBreakerFactory.create(AnalyticsClientConfiguration.ANALYTICS_GROUP)
                    .run(() -> {
                            call.run();
                            log.info("{} completed.", operation);
                            return null;
                        },
                throwable -> {
                            log.error("{} Training summary was not reported to the analytics service.", operation, throwable);
                            return null;
                        }
                    );
        } finally {
            MDC.remove(TraceIdFilter.TRACE_ID_MDC_KEY);
        }
    }
}
