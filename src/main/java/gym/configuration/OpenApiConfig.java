package gym.configuration;

import gym.controller.AuthenticationController;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Gym API", version = "1.0", description = OpenApiConfig.DESCRIPTION),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME))
@SecurityScheme(
        name = OpenApiConfig.BEARER_SCHEME,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "The `accessToken` returned by `POST /auth/login`, without the word `Bearer`.")
public class OpenApiConfig {
    static final String BEARER_SCHEME = "bearerAuth";
    static final String DESCRIPTION = """
            Trainees, trainers and their trainings.

            ## Authentication
            Call `POST /auth/login`, copy `accessToken` from the response and paste it into **Authorize**.
            Every call except login and registration needs a token.
            The description of each call names the role it needs.

            A token stops working when it expires, and immediately when its user logs out, changes the password,
            or is deactivated or deleted.

            ## Tracing
            Send the `X-Request-Id` header to set the trace id of a call; otherwise the application generates a UUID.
            Only error responses return it, as `traceId` in the body.

            ## CORS
            Browsers can call the API only from these origins: `${cors.allowed-origins}`.
            Requests from other origins get `403` with a plain text body.
            Clients that are not browsers are not affected.

            ## Errors
            Errors are returned as `application/problem+json`. `detail` explains what went wrong,
            and lists all violations when validation fails.
            """;

    private static final String PROBLEM_SCHEMA = "Problem";
    private static final String PROBLEM_MEDIA_TYPE = org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    @Bean
    public OpenApiCustomizer problemSchemaCustomizer() {
        return openApi -> openApi.getComponents().addSchemas(PROBLEM_SCHEMA, problemSchema());
    }

    @Bean
    public OperationCustomizer commonErrorsCustomizer() {
        return (operation, handlerMethod) -> {
            boolean hasInput = operation.getRequestBody() != null || operation.getParameters() != null;
            boolean isSecured = operation.getSecurity() == null || !operation.getSecurity().isEmpty();
            boolean needsRole = isSecured && handlerMethod.getBeanType() != AuthenticationController.class;
            if (hasInput) {
                addError(operation, "400", "The request is malformed or fails validation.");
            }
            if (isSecured) {
                addError(operation, "401", "The token is missing, invalid, expired or revoked.");
            }
            if (needsRole) {
                addError(operation, "403", "The token has the wrong role, or belongs to another profile.");
            }
            operation.getResponses().forEach((code, response) -> {
                if (code.startsWith("4")) {
                    response.setContent(problemContent());
                }
            });
            return operation;
        };
    }

    private static void addError(Operation operation, String code, String description) {
        operation.getResponses().putIfAbsent(code, new ApiResponse().description(description));
    }

    private static Content problemContent() {
        var schema = new Schema<>().$ref(PROBLEM_SCHEMA);
        return new Content().addMediaType(PROBLEM_MEDIA_TYPE, new MediaType().schema(schema));
    }

    private static Schema<?> problemSchema() {
        return new ObjectSchema()
                .addProperty("type", new StringSchema().format("uri")
                        .example("http://localhost:8080/problems/authentication-required"))
                .addProperty("title", new StringSchema().example("Authentication Required"))
                .addProperty("status", new IntegerSchema().example(401))
                .addProperty("detail", new StringSchema().example("A valid access token is required."))
                .addProperty("instance", new StringSchema().format("uri-reference").example("/trainees"))
                .addProperty("traceId", new StringSchema().example("5130ce0d-9d30-47c3-9296-312f816c8792"));
    }
}
