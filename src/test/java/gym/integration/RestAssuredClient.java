package gym.integration;

import gym.configuration.filters.TraceIdFilter;
import gym.data.UserEntity;
import io.restassured.RestAssured;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.core.env.Environment;
import tools.jackson.databind.json.JsonMapper;

@TestComponent
public class RestAssuredClient {
    private static final String PORT_PROPERTY = "local.server.port";

    private final Environment environment;
    private final TestTokens testTokens;
    private final RestAssuredConfig config;

    public RestAssuredClient(Environment environment, TestTokens testTokens, JsonMapper jsonMapper) {
        this.environment = environment;
        this.testTokens = testTokens;
        var mapperConfig = ObjectMapperConfig.objectMapperConfig()
                .jackson3ObjectMapperFactory((type, charset) -> jsonMapper);
        this.config = RestAssuredConfig.config().objectMapperConfig(mapperConfig);
    }

    public RequestSpecification as(UserEntity user, int tokenVersion) {
        return RestAssured.given()
                .config(config)
                .port(environment.getRequiredProperty(PORT_PROPERTY, Integer.class))
                .header(TraceIdFilter.TRACE_ID_HEADER, TestProblems.TRACE_ID)
                .contentType(ContentType.JSON)
                .auth().oauth2(testTokens.accessToken(user, tokenVersion));
    }
}
