package gym.integration;

import gym.configuration.filters.TraceIdFilter;
import gym.data.UserEntity;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@TestComponent
public class ApiClient {
    private final MockMvcTester mockMvc;
    private final JsonMapper jsonMapper;

    public ApiClient(MockMvcTester mockMvc, JsonMapper jsonMapper) {
        this.mockMvc = mockMvc;
        this.jsonMapper = jsonMapper;
    }

    public MvcTestResult send(HttpMethod method, String uri) {
        return request(method, uri).exchange();
    }

    public MvcTestResult send(HttpMethod method, String uri, Object body) {
        return withBody(request(method, uri), body).exchange();
    }

    public MvcTestResult sendAs(UserEntity user, HttpMethod method, String uri) {
        return request(method, uri).with(authenticated(user)).exchange();
    }

    public MvcTestResult sendAs(UserEntity user, HttpMethod method, String uri, Object body) {
        return withBody(request(method, uri), body).with(authenticated(user)).exchange();
    }

    public MvcTestResult sendWithToken(String token, HttpMethod method, String uri) {
        return request(method, uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
    }

    private MockMvcTester.MockMvcRequestBuilder request(HttpMethod method, String uri) {
        return mockMvc.method(method).uri(uri).header(TraceIdFilter.TRACE_ID_HEADER, TestProblems.TRACE_ID);
    }

    private MockMvcTester.MockMvcRequestBuilder withBody(MockMvcTester.MockMvcRequestBuilder builder, Object body) {
        return builder.contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(body));
    }

    private static RequestPostProcessor authenticated(UserEntity user) {
        return jwt()
                .jwt(token -> token.subject(user.getId().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
    }
}
