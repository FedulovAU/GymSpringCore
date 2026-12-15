package gym.monitoring;

import gym.configuration.DatabaseHealthConfigurationProperties;
import gym.repository.DatabaseHealthRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Status;
import org.springframework.dao.QueryTimeoutException;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DatabaseResponseTimeHealthIndicatorTest {

    private static final Duration GENEROUS_LIMIT = Duration.ofMinutes(1);
    private static final Duration UNREACHABLE_LIMIT = Duration.ZERO;

    @Mock
    private DatabaseHealthRepository databaseHealthRepository;

    @Test
    void health_responseWithinLimit_returnsUp() {
        assertEquals(Status.UP, indicator(GENEROUS_LIMIT).health().getStatus());
        verify(databaseHealthRepository).ping();
    }

    @Test
    void health_responseSlowerThanLimit_returnsDown() {
        assertEquals(Status.DOWN, indicator(UNREACHABLE_LIMIT).health().getStatus());
        verify(databaseHealthRepository).ping();
    }

    @Test
    void health_queryTimesOut_returnsDown() {
        doThrow(new QueryTimeoutException("Query timed out.")).when(databaseHealthRepository).ping();

        assertEquals(Status.DOWN, indicator(GENEROUS_LIMIT).health().getStatus());
        verify(databaseHealthRepository).ping();
    }

    private DatabaseResponseTimeHealthIndicator indicator(Duration responseTimeMax) {
        var properties = new DatabaseHealthConfigurationProperties(responseTimeMax);
        return new DatabaseResponseTimeHealthIndicator(databaseHealthRepository, properties);
    }
}
