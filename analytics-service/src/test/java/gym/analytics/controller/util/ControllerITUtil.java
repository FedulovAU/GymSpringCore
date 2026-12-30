package gym.analytics.controller.util;

import gym.analytics.dto.request.TrainingEvent;
import gym.analytics.dto.request.TrainingEvents;
import gym.analytics.enums.ActionType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

public final class ControllerITUtil {
    private ControllerITUtil() {
    }

    public static TrainingEvent buildTrainingEvent(ActionType actionType) {
        return new TrainingEvent(
                "Anna_Lee",
                "Anna",
                "Lee",
                true,
                LocalDateTime.of(2030, 1, 15, 18, 0),
                45,
                actionType);
    }

    public static TrainingEvents buildTrainingEvents(ActionType actionType) {
        return new TrainingEvents(List.of(buildTrainingEvent(actionType)));
    }

    public static RequestPostProcessor authenticatedTrainee(long id) {
        return jwt()
                .jwt(token -> token.subject(String.valueOf(id)))
                .authorities(new SimpleGrantedAuthority("ROLE_TRAINEE"));
    }

    public static RequestPostProcessor authenticatedTrainer(long id) {
        return jwt()
                .jwt(token -> token.subject(String.valueOf(id)))
                .authorities(new SimpleGrantedAuthority("ROLE_TRAINER"));
    }
}
