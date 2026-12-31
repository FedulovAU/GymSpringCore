package gym.analytics.configuration;

import gym.analytics.service.exception.AuthenticationRequiredException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Slf4j
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final HandlerExceptionResolver exceptionResolver;

    public RestAuthenticationEntryPoint(HandlerExceptionResolver handlerExceptionResolver) {
        this.exceptionResolver = handlerExceptionResolver;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        var authenticationRequired = new AuthenticationRequiredException("A valid access token is required.");
        exceptionResolver.resolveException(request, response, null, authenticationRequired);
        log.warn("{} {} -> {}", request.getMethod(), request.getRequestURI(), response.getStatus());
    }
}
