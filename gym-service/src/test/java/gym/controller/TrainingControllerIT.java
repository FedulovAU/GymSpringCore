package gym.controller;

import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import gym.client.dto.TrainingEvent;
import gym.client.enums.ActionType;
import gym.configuration.filters.TraceIdFilter;
import gym.controller.util.ControllerITUtil;
import gym.dto.request.AddTraining;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.integration.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.jdbc.Sql;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static gym.controller.util.ControllerITUtil.buildTrainingRequest;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@Import(PostgresTestConfiguration.class)
@Sql({"/clean.sql", "/prepare_training_data.sql"})
@WireMockTest(httpPort = 8081)

public class TrainingControllerIT {
    private static final String TRAINING_SUMMARIES_URL = "/training-summaries";
    private static final Duration ANALYTICS_REPORT_TIMEOUT = Duration.ofSeconds(3);

    private final JwtEncoder jwtEncoder;
    private final JsonMapper jsonMapper;

    @LocalServerPort
    int port;

    TrainingControllerIT(JwtEncoder jwtEncoder,
                         JsonMapper jsonMapper) {
        this.jwtEncoder = jwtEncoder;
        this.jsonMapper = jsonMapper;
    }

    @BeforeEach
    void stubAnalytics() {
        stubFor(post(urlEqualTo(TRAINING_SUMMARIES_URL))
                .willReturn(ok()));
    }

    @Test
    void add_validAddTrainingRequest_returnsOk() {
        long MiaWongUserId = 2L;
        long MiaWongTrainerId = 20L;
        long JohnSmithTraineeId = 10L;

        var addTrainingRequest = buildTrainingRequest(JohnSmithTraineeId, MiaWongTrainerId);

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(MiaWongUserId, 1, Role.TRAINER))
                .getTokenValue();

        postTraining(addTrainingRequest, token)
            .then()
            .statusCode(HttpStatus.OK.value());
    }

    @Test
    @Sql({"/clean.sql", "/prepare_training_data.sql"})
    void add_trainingOverlapsWithOtherTraining_conflictError() {
        long MiaWongUserId = 2L;
        long MiaWongTrainerId = 20L;
        long JohnSmithTraineeId = 10L;

        var addTrainingRequest = new AddTraining(
            JohnSmithTraineeId,
            MiaWongTrainerId,
            "Future Yoga",
            LocalDateTime.of(2099, 12, 1,9, 0),
            60
        );

        var token = jwtEncoder
            .encode(ControllerITUtil.accessTokenParams(MiaWongUserId, 1, Role.TRAINER))
            .getTokenValue();

        postTraining(addTrainingRequest, token)
            .then()
            .statusCode(HttpStatus.CONFLICT.value());
    }

    @Test
    void getTrainingTypes_validToken_returnsTrainingTypes() {
        long JohnSmithUserId = 1L;

        var expectedResponse = List.of(
            new TrainingTypeReference(1L, TrainingType.BODY_BUILDING),
            new TrainingTypeReference(2L, TrainingType.CROSSFIT),
            new TrainingTypeReference(3L, TrainingType.FITNESS)
        );


        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(JohnSmithUserId, 1, Role.TRAINEE))
                .getTokenValue();

        var actual = given()
            .port(port)
            .auth().oauth2(token)
        .when()
            .get("/trainings/training-types")
        .then()
            .statusCode(HttpStatus.OK.value())
        .extract()
            .as(TrainingTypes.class);

        assertThat(actual.trainingTypes())
                .containsExactlyInAnyOrderElementsOf(expectedResponse);

    }

    @Test
    void getTrainingTypes_notATraineeTole_forbiddenError() {
        long JohnSmithUserId = 1L;

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(JohnSmithUserId, 1, Role.TRAINER))
                .getTokenValue();

        given()
            .port(port)
            .auth().oauth2(token)
        .when()
            .get("/trainings/training-types")
        .then()
            .statusCode(HttpStatus.FORBIDDEN.value());
    }

    @Test
    @Sql({"/clean.sql", "/prepare_training_data.sql"})
    void add_validAddTrainingRequest_reportsTrainingToAnalytics() {
        long MiaWongUserId = 2L;
        long MiaWongTrainerId = 20L;
        long JohnSmithTraineeId = 10L;

        var addTrainingRequest = buildTrainingRequest(JohnSmithTraineeId, MiaWongTrainerId);

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(MiaWongUserId, 1, Role.TRAINER))
                .getTokenValue();

        var expectedEvent = new TrainingEvent(
                "Mia_Wong",
                "Mia",
                "Wong",
                true,
                addTrainingRequest.trainingDate(),
                addTrainingRequest.trainingDurationMinutes(),
                ActionType.ADD
        );

        postTraining(addTrainingRequest, token)
            .then()
            .statusCode(HttpStatus.OK.value());

        await()
                .atMost(ANALYTICS_REPORT_TIMEOUT)
                .untilAsserted(() ->
                        verify(postRequestedFor(urlEqualTo(TRAINING_SUMMARIES_URL))
                                .withHeader("Authorization", equalTo("Bearer " + token))
                                .withHeader(TraceIdFilter.TRACE_ID_HEADER, matching(".+"))
                                .withRequestBody(equalToJson(jsonMapper.writeValueAsString(expectedEvent)))
                        )
                );
    }

    @Test
    @Sql({"/clean.sql", "/prepare_training_data.sql"})
    void add_analyticsRespondsWithServerError_returnsOk() {
        long MiaWongUserId = 2L;
        long MiaWongTrainerId = 20L;
        long JohnSmithTraineeId = 10L;

        var addTrainingRequest = buildTrainingRequest(JohnSmithTraineeId, MiaWongTrainerId);

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(MiaWongUserId, 1, Role.TRAINER))
                .getTokenValue();

        stubFor(post(urlEqualTo(TRAINING_SUMMARIES_URL))
                .willReturn(serverError()));

        postTraining(addTrainingRequest, token)
            .then()
            .statusCode(HttpStatus.OK.value());

        await().atMost(ANALYTICS_REPORT_TIMEOUT).untilAsserted(() ->
                verify(postRequestedFor(urlEqualTo(TRAINING_SUMMARIES_URL))));
    }

    private Response postTraining(AddTraining body, String token) {
        return given()
                .port(port)
                    .auth().oauth2(token)
                    .contentType(MediaType.APPLICATION_JSON_VALUE)
                    .body(jsonMapper.writeValueAsString(body))
                .when()
                    .post("/trainings");
    }

}
