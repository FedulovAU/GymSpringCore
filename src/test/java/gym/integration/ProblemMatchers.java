package gym.integration;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.ResultMatcher;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public final class ProblemMatchers {
    private static final String TYPE_BASE_URI = "http://localhost:8080/problems/";

    private ProblemMatchers() {
    }

    public static ResultMatcher problem(HttpStatus status, String type) {
        return result -> {
            status().is(status.value()).match(result);
            jsonPath("$.type").value(TYPE_BASE_URI + type).match(result);
            jsonPath("$.traceId").isNotEmpty().match(result);
        };
    }
}
