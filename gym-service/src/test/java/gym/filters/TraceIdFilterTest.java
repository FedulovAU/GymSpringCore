package gym.filters;

import gym.configuration.filters.TraceIdFilter;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TraceIdFilterTest {

    private static final String TRACE_ID = "4b1e2c4f-8a5d-4f0e-9c3a-2d7b6e1f0a99";

    private final TraceIdFilter filter = new TraceIdFilter();

    private static String filterAndGetMdcTraceId(TraceIdFilter filter, MockHttpServletRequest request)
            throws ServletException, IOException {
        var traceId = new AtomicReference<String>();
        filter.doFilter(request, new MockHttpServletResponse(),
                (_, _) -> traceId.set(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY)));
        return traceId.get();
    }

    @Test
    void doFilter_traceIdHeaderPresent_usesHeaderValueAndClearsMdc() throws ServletException, IOException {
        var request = new MockHttpServletRequest("GET", "/trainees");
        request.addHeader(TraceIdFilter.TRACE_ID_HEADER, TRACE_ID);

        assertEquals(TRACE_ID, filterAndGetMdcTraceId(filter, request));
        assertEquals(TRACE_ID, request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE));
        assertNull(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY));
    }

    @Test
    void doFilter_blankTraceIdHeader_generatesTraceId() throws ServletException, IOException {
        var request = new MockHttpServletRequest("GET", "/trainees");
        request.addHeader(TraceIdFilter.TRACE_ID_HEADER, " ");

        var traceId = filterAndGetMdcTraceId(filter, request);

        assertDoesNotThrow(() -> UUID.fromString(traceId));
        assertEquals(traceId, request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE));
    }
}
