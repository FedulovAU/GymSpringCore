package gym.configuration;

import gym.integration.ApiClient;
import gym.integration.ControllerIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerIT
class OpenApiConfigIT {

    private static final String API_DOCS = "/v3/api-docs";
    private static final String PROBLEM_REF = "#/components/schemas/Problem";

    private final ApiClient apiClient;

    OpenApiConfigIT(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Test
    void swaggerUi_noToken_isPublic() throws Exception {
        apiClient.send(HttpMethod.GET, "/swagger-ui/index.html").andExpect(status().isOk());
    }

    @Test
    void apiDocs_publicEndpoint_needsNoToken() throws Exception {
        apiClient.send(HttpMethod.GET, API_DOCS)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/trainees'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/trainees'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/trainees'].post.responses['401']").doesNotExist());
    }

    @Test
    void apiDocs_protectedEndpoint_listsSuccessAndErrors() throws Exception {
        var responses = "$.paths['/trainings'].post.responses";
        var problemRef = "['content']['application/problem+json'].schema.$ref";

        apiClient.send(HttpMethod.GET, API_DOCS)
                .andExpect(jsonPath("$.paths['/trainings'].post.security").doesNotExist())
                .andExpect(jsonPath(responses + "['200']").exists())
                .andExpect(jsonPath(responses + "['400']" + problemRef).value(PROBLEM_REF))
                .andExpect(jsonPath(responses + "['401']" + problemRef).value(PROBLEM_REF))
                .andExpect(jsonPath(responses + "['403']" + problemRef).value(PROBLEM_REF))
                .andExpect(jsonPath(responses + "['404']" + problemRef).value(PROBLEM_REF))
                .andExpect(jsonPath(responses + "['409']" + problemRef).value(PROBLEM_REF));
    }

    @Test
    void apiDocs_configuredLimits_areResolved() throws Exception {
        apiClient.send(HttpMethod.GET, API_DOCS).andExpect(content().string(not(containsString("${"))));
    }
}
