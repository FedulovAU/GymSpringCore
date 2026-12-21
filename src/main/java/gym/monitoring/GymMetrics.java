package gym.monitoring;

import gym.enums.Role;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class GymMetrics {
    private final MeterRegistry meterRegistry;

    public GymMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void countRegistration(Role role) {
        meterRegistry.counter("gym.registrations", "role", role.name().toLowerCase()).increment();
    }

    public void countAuthenticationFailure() {
        meterRegistry.counter("gym.authentication.failures").increment();
    }
}
