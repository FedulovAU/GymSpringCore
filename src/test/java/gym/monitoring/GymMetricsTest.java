package gym.monitoring;

import gym.enums.Role;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GymMetricsTest {

    private MeterRegistry meterRegistry;
    private GymMetrics gymMetrics;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        gymMetrics = new GymMetrics(meterRegistry);
    }

    @Test
    void countRegistration_trainee_incrementsOnlyTraineeCounter() {
        gymMetrics.countRegistration(Role.TRAINEE);

        assertEquals(1, meterRegistry.get("gym.registrations").tag("role", "trainee").counter().count());
        assertNull(meterRegistry.find("gym.registrations").tag("role", "trainer").counter());
    }

    @Test
    void countAuthenticationFailure_rejectedLogin_incrementsCounter() {
        gymMetrics.countAuthenticationFailure();

        assertEquals(1, meterRegistry.get("gym.authentication.failures").counter().count());
    }
}
