package gym.controller;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerMapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestCallLoggingInterceptorTest {

    private static final String METHOD = "GET";
    private static final String ROUTE = "/trainees/{id}";
    private static final Object HANDLER = new Object();

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private RestCallLoggingInterceptor interceptor;
    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        interceptor = new RestCallLoggingInterceptor();
        logger = (Logger) LoggerFactory.getLogger(RestCallLoggingInterceptor.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
    }

    @Test
    void afterCompletion_successStatus_logsInfo() {
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn(ROUTE);
        when(request.getMethod()).thenReturn(METHOD);
        when(response.getStatus()).thenReturn(200);

        interceptor.afterCompletion(request, response, HANDLER, null);

        var event = appender.list.getFirst();
        assertEquals(1, appender.list.size());
        assertEquals(Level.INFO, event.getLevel());
        assertEquals("GET /trainees/{id} -> 200", event.getFormattedMessage());
        verify(request).getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        verify(request).getMethod();
        verify(response, times(2)).getStatus();
    }

    @Test
    void afterCompletion_errorStatus_logsWarn() {
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn(ROUTE);
        when(request.getMethod()).thenReturn(METHOD);
        when(response.getStatus()).thenReturn(404);

        interceptor.afterCompletion(request, response, HANDLER, null);

        var event = appender.list.getFirst();
        assertEquals(1, appender.list.size());
        assertEquals(Level.WARN, event.getLevel());
        assertEquals("GET /trainees/{id} -> 404", event.getFormattedMessage());
        verify(request).getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        verify(request).getMethod();
        verify(response, times(2)).getStatus();
    }

    @Test
    void afterCompletion_unhandledException_logsErrorWithExceptionName() {
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn(ROUTE);
        when(request.getMethod()).thenReturn(METHOD);

        interceptor.afterCompletion(request, response, HANDLER, new IllegalStateException());

        var event = appender.list.getFirst();
        assertEquals(1, appender.list.size());
        assertEquals(Level.ERROR, event.getLevel());
        assertEquals("GET /trainees/{id} -> failed unhandled IllegalStateException.", event.getFormattedMessage());
        verify(request).getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        verify(request).getMethod();
        verifyNoInteractions(response);
    }
}
