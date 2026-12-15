package gym.monitoring;

import gym.enums.Role;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        assertEquals(0, meterRegistry.get("gym.registrations").tag("role", "trainer").counter().count());
    }

    @Test
    void countAuthenticationFailure_trainer_incrementsOnlyTrainerCounter() {
        gymMetrics.countAuthenticationFailure(Role.TRAINER);

        assertEquals(1, meterRegistry.get("gym.authentication.failures").tag("role", "trainer").counter().count());
        assertEquals(0, meterRegistry.get("gym.authentication.failures").tag("role", "trainee").counter().count());
    }
}
