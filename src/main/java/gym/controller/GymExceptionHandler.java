package gym.controller;

import gym.configuration.ProblemDetailConfigurationProperties;
import gym.configuration.filters.TraceIdFilter;
import gym.service.exception.AuthenticationRequiredException;
import gym.service.exception.CannotRegisterTraineeException;
import gym.service.exception.CannotRegisterTrainerException;
import gym.service.exception.CannotScheduleTrainingException;
import gym.service.exception.IncorrectCurrentPasswordException;
import gym.service.exception.InvalidCredentialsException;
import gym.service.exception.NotProfileOwnerException;
import gym.service.exception.ProfileNotFoundException;
import gym.service.exception.TooManyLoginAttemptsException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GymExceptionHandler extends ResponseEntityExceptionHandler {
    private static final String TRACE_ID_PROPERTY = "traceId";

    private final ProblemDetailConfigurationProperties properties;

    public GymExceptionHandler(ProblemDetailConfigurationProperties properties) {
        this.properties = properties;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception, WebRequest request) {
        var status = HttpStatus.UNAUTHORIZED;
        return problem(status, "authentication-failed", "Authentication Failed", exception.getMessage(), request);
    }

    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ProblemDetail handleTooManyLoginAttempts(TooManyLoginAttemptsException exception, WebRequest request) {
        var status = HttpStatus.TOO_MANY_REQUESTS;
        var title = "Too Many Login Attempts";
        return problem(status, "too-many-login-attempts", title, exception.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationRequiredException.class)
    public ProblemDetail handleAuthenticationRequired(AuthenticationRequiredException exception, WebRequest request) {
        var status = HttpStatus.UNAUTHORIZED;
        var title = "Authentication Required";
        return problem(status, "authentication-required", title, exception.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException exception, WebRequest request) {
        var status = HttpStatus.FORBIDDEN;
        return problem(status, "access-denied", "Access Denied", exception.getMessage(), request);
    }

    @ExceptionHandler(NotProfileOwnerException.class)
    public ProblemDetail handleNotProfileOwner(NotProfileOwnerException exception, WebRequest request) {
        var status = HttpStatus.FORBIDDEN;
        return problem(status, "not-profile-owner", "Not Profile Owner", exception.getMessage(), request);
    }

    @ExceptionHandler(IncorrectCurrentPasswordException.class)
    public ProblemDetail handleIncorrectCurrentPassword(
            IncorrectCurrentPasswordException exception,
            WebRequest request) {
        var status = HttpStatus.BAD_REQUEST;
        var title = "Incorrect Current Password";
        return problem(status, "incorrect-current-password", title, exception.getMessage(), request);
    }

    @ExceptionHandler(ProfileNotFoundException.class)
    public ProblemDetail handleProfileNotFound(ProfileNotFoundException exception, WebRequest request) {
        var status = HttpStatus.NOT_FOUND;
        return problem(status, "profile-not-found", "Profile Not Found", exception.getMessage(), request);
    }

    @ExceptionHandler(CannotScheduleTrainingException.class)
    public ProblemDetail handleCannotSchedule(CannotScheduleTrainingException exception, WebRequest request) {
        var status = HttpStatus.CONFLICT;
        var title = "Training Cannot Be Scheduled";
        return problem(status, "training-cannot-be-scheduled", title, exception.getMessage(), request);
    }

    @ExceptionHandler(CannotRegisterTraineeException.class)
    public ProblemDetail handleCannotRegisterTrainee(CannotRegisterTraineeException exception, WebRequest request) {
        var status = HttpStatus.CONFLICT;
        var title = "Trainee Cannot Be Registered";
        return problem(status, "trainee-cannot-be-registered", title, exception.getMessage(), request);
    }

    @ExceptionHandler(CannotRegisterTrainerException.class)
    public ProblemDetail handleCannotRegisterTrainer(CannotRegisterTrainerException exception, WebRequest request) {
        var status = HttpStatus.CONFLICT;
        var title = "Trainer Cannot Be Registered";
        return problem(status, "trainer-cannot-be-registered", title, exception.getMessage(), request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        var detail = exception.getBindingResult().getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining(" "));
        var problem = problem(status, "validation-failed", "Validation Failed", detail, request);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        var detail = "Request body is missing or is not valid JSON of the expected structure.";
        var problem = problem(status, "malformed-request-body", "Malformed Request Body", detail, request);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private ProblemDetail problem(
            HttpStatusCode status,
            String type,
            String title,
            String detail,
            WebRequest request) {
        var problem = ProblemDetail.forStatus(status);
        problem.setType(properties.typeBaseUri().resolve(type));
        problem.setTitle(title);
        problem.setDetail(detail);
        problem.setInstance(URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
        var traceId = request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        problem.setProperty(TRACE_ID_PROPERTY, traceId);
        return problem;
    }
}
