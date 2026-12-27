package gym.controller;

import gym.controller.util.ControllerITUtil;
import gym.dto.request.AddTraining;
import gym.dto.response.TrainingTypeReference;
import gym.dto.response.TrainingTypes;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.integration.*;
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

import java.time.LocalDateTime;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@Import(PostgresTestConfiguration.class)
@Sql({"/clean.sql", "/prepare_training_data.sql"})

public class TrainingControllerIT {
    private final JwtEncoder jwtEncoder;
    private final JsonMapper jsonMapper;

    @LocalServerPort
    int port;

    TrainingControllerIT(JwtEncoder jwtEncoder,
                         JsonMapper jsonMapper) {
        this.jwtEncoder = jwtEncoder;
        this.jsonMapper = jsonMapper;
    }

    @Test
    void add_validAddTrainingRequest_returnsOk() {
        long MiaWongUserId = 2L;
        long MiaWongTrainerId = 20L;

        long JohnSmithTraineeId = 10L;

        var addTrainingRequest = new AddTraining(
                JohnSmithTraineeId,
                MiaWongTrainerId,
                "Morning Yoga",
                LocalDateTime.now().plusDays(1),
                60
        );

        var token = jwtEncoder
                .encode(ControllerITUtil.accessTokenParams(MiaWongUserId, 1, Role.TRAINER))
                .getTokenValue();

        given()
            .port(port)
            .auth().oauth2(token)
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .body(jsonMapper.writeValueAsString(addTrainingRequest))
        .when()
            .post("/trainings")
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

        given()
            .port(port)
            .auth().oauth2(token)
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .body(jsonMapper.writeValueAsString(addTrainingRequest))
        .when()
            .post("/trainings")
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

}
