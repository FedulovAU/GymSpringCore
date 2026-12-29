package gym.client;

import gym.client.dto.TrainingEvent;
import gym.client.dto.TrainingEvents;
import gym.configuration.filters.TraceIdFilter;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange("/training-summaries")
public interface AnalyticsClient {

    @PostExchange
    void recordTraining(
            @RequestHeader String authorization,
            @RequestHeader(TraceIdFilter.TRACE_ID_HEADER) String traceId,
            @RequestBody TrainingEvent event);

    @PostExchange("/batch")
    void recordTrainings(
            @RequestHeader String authorization,
            @RequestHeader(TraceIdFilter.TRACE_ID_HEADER) String traceId,
            @RequestBody TrainingEvents events);
}
