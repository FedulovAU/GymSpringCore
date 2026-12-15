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
            authenticationFailures(role);
        }
    }

    public void countRegistration(Role role) {
        registrations(role).increment();
    }

    public void countAuthenticationFailure(Role role) {
        authenticationFailures(role).increment();
    }

    private Counter registrations(Role role) {
        return Counter.builder("gym.registrations")
                .description("Number of registered trainees and trainers.")
                .tag("role", role.name().toLowerCase())
                .register(meterRegistry);
    }

    private Counter authenticationFailures(Role role) {
        return Counter.builder("gym.authentication.failures")
                .description("Number of requests rejected because of invalid credentials.")
                .tag("role", role.name().toLowerCase())
                .register(meterRegistry);
    }
}
