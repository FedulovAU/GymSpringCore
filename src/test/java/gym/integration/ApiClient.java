package gym.integration;

import gym.dto.request.Credentials;
import gym.dto.response.AccessToken;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@TestComponent
public class ApiClient {
    private final MockMvc mockMvc;
    private final JsonMapper jsonMapper;

    public ApiClient(MockMvc mockMvc, JsonMapper jsonMapper) {
        this.mockMvc = mockMvc;
        this.jsonMapper = jsonMapper;
    }

    public String login(String username) throws Exception {
        var credentials = new Credentials(username, TestEntities.PASSWORD);
        var response = send(HttpMethod.POST, "/auth/login", credentials).andReturn().getResponse();
        return jsonMapper.readValue(response.getContentAsString(), AccessToken.class).accessToken();
    }

    public ResultActions send(HttpMethod method, String uri) throws Exception {
        return mockMvc.perform(request(method, uri));
    }

    public ResultActions send(HttpMethod method, String uri, Object body) throws Exception {
        return mockMvc.perform(withBody(request(method, uri), body));
    }

    public ResultActions sendAs(String token, HttpMethod method, String uri) throws Exception {
        return mockMvc.perform(withToken(request(method, uri), token));
    }

    public ResultActions sendAs(String token, HttpMethod method, String uri, Object body) throws Exception {
        return mockMvc.perform(withBody(withToken(request(method, uri), token), body));
    }

    private MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder builder, Object body) {
        return builder.contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(body));
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder builder, String token) {
        return builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
}
