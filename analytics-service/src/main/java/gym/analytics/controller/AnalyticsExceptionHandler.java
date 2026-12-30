package gym.analytics.controller;

import gym.analytics.configuration.ProblemDetailConfigurationProperties;
import gym.analytics.configuration.filters.TraceIdFilter;
import gym.analytics.service.exception.AuthenticationRequiredException;
import gym.analytics.service.exception.SummaryNotFoundException;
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
public class AnalyticsExceptionHandler extends ResponseEntityExceptionHandler {
    private static final String TRACE_ID_PROPERTY = "traceId";

    private final ProblemDetailConfigurationProperties properties;

    public AnalyticsExceptionHandler(ProblemDetailConfigurationProperties properties) {
        this.properties = properties;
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

    @ExceptionHandler(SummaryNotFoundException.class)
    public ProblemDetail handleSummaryNotFound(SummaryNotFoundException exception, WebRequest request) {
        var status = HttpStatus.NOT_FOUND;
        return problem(status, "summary-not-found", "Summary Not Found", exception.getMessage(), request);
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
