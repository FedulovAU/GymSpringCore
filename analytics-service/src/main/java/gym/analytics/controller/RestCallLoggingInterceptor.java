package gym.analytics.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

@Slf4j
public class RestCallLoggingInterceptor implements HandlerInterceptor {

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception exception) {
        var route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (exception != null) {
            var exceptionName = exception.getClass().getSimpleName();
            log.error("{} {} -> failed unhandled {}.", request.getMethod(), route, exceptionName);
        } else if (response.getStatus() >= 400) {

            log.warn("{} {} -> {}", request.getMethod(), route, response.getStatus());
        } else {
            log.info("{} {} -> {}", request.getMethod(), route, response.getStatus());
        }
    }
}
