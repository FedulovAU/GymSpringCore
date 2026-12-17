package gym.monitoring;

import gym.enums.Role;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class GymMetrics {
    private final MeterRegistry meterRegistry;

    public GymMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        for (Role role : Role.values()) {
            registrations(role);
        }
        authenticationFailures();
    }

    public void countRegistration(Role role) {
        registrations(role).increment();
    }

    public void countAuthenticationFailure() {
        authenticationFailures().increment();
    }

    private Counter registrations(Role role) {
        return Counter.builder("gym.registrations")
                .description("Number of registered trainees and trainers.")
                .tag("role", role.name().toLowerCase())
                .register(meterRegistry);
    }

    private Counter authenticationFailures() {
        return Counter.builder("gym.authentication.failures")
                .description("Number of rejected login attempts.")
                .register(meterRegistry);
    }
}
