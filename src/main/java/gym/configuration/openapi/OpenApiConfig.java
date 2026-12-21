package gym.configuration.openapi;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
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
}
