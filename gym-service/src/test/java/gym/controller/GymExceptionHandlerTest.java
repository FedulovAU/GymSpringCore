package gym.controller;

import gym.configuration.ProblemDetailConfigurationProperties;
import gym.configuration.filters.TraceIdFilter;
import gym.service.exception.CannotRegisterTraineeException;
import gym.service.exception.CannotRegisterTrainerException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GymExceptionHandlerTest {

    private static final URI TYPE_BASE_URI = URI.create("http://localhost:8080/problems/");
    private static final String MESSAGE = "Cannot be registered. Please try again.";
    private static final String TRACE_ID = "trace-1";
    private static final Throwable CAUSE = new IllegalStateException("uq_users_username");

    private GymExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GymExceptionHandler(new ProblemDetailConfigurationProperties(TYPE_BASE_URI));
    }

    @Test
    void handleCannotRegisterTrainee_registrationFailed_returnsConflict() {
        var request = new ServletWebRequest(new MockHttpServletRequest("POST", "/trainees"));
        request.getRequest().setAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE, TRACE_ID);
        var exception = new CannotRegisterTraineeException(MESSAGE, CAUSE);

        var problem = handler.handleCannotRegisterTrainee(exception, request);

        assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
        assertEquals(TYPE_BASE_URI.resolve("trainee-cannot-be-registered"), problem.getType());
        assertEquals(MESSAGE, problem.getDetail());
        assertEquals(TRACE_ID, problem.getProperties().get("traceId"));
    }

    @Test
    void handleCannotRegisterTrainer_registrationFailed_returnsConflict() {
        var request = new ServletWebRequest(new MockHttpServletRequest("POST", "/trainers"));
        var exception = new CannotRegisterTrainerException(MESSAGE, CAUSE);

        var problem = handler.handleCannotRegisterTrainer(exception, request);

        assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
        assertEquals(TYPE_BASE_URI.resolve("trainer-cannot-be-registered"), problem.getType());
        assertEquals(MESSAGE, problem.getDetail());
    }
}
