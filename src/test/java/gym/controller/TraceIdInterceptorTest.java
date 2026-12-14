package gym.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceIdInterceptorTest {

    private static final String TRACE_ID = "4b1e2c4f-8a5d-4f0e-9c3a-2d7b6e1f0a99";
    private static final Object HANDLER = new Object();

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private TraceIdInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new TraceIdInterceptor();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void preHandle_traceIdHeaderPresent_usesHeaderValue() {
        when(request.getHeader(TraceIdInterceptor.TRACE_ID_HEADER)).thenReturn(TRACE_ID);

        assertTrue(interceptor.preHandle(request, response, HANDLER));
        assertEquals(TRACE_ID, MDC.get(TraceIdInterceptor.TRACE_ID_MDC_KEY));
        verify(request).getHeader(TraceIdInterceptor.TRACE_ID_HEADER);
        verify(request).setAttribute(TraceIdInterceptor.TRACE_ID_ATTRIBUTE, TRACE_ID);
        verifyNoInteractions(response);
    }

    @Test
    void preHandle_blankTraceIdHeader_generatesTraceId() {
        when(request.getHeader(TraceIdInterceptor.TRACE_ID_HEADER)).thenReturn(" ");

        assertTrue(interceptor.preHandle(request, response, HANDLER));
        var traceId = MDC.get(TraceIdInterceptor.TRACE_ID_MDC_KEY);
        assertDoesNotThrow(() -> UUID.fromString(traceId));
        verify(request).getHeader(TraceIdInterceptor.TRACE_ID_HEADER);
        verify(request).setAttribute(TraceIdInterceptor.TRACE_ID_ATTRIBUTE, traceId);
        verifyNoInteractions(response);
    }

    @Test
    void afterCompletion_traceIdInMdc_removesTraceId() {
        MDC.put(TraceIdInterceptor.TRACE_ID_MDC_KEY, TRACE_ID);

        interceptor.afterCompletion(request, response, HANDLER, null);

        assertNull(MDC.get(TraceIdInterceptor.TRACE_ID_MDC_KEY));
        verifyNoInteractions(request, response);
    }
}
