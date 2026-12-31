package gym.analytics.configuration.openapi;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Gym Analytics API", version = "1.0", description = OpenApiConfig.DESCRIPTION),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME))
@SecurityScheme(
        name = OpenApiConfig.BEARER_SCHEME,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "The `accessToken` the gym service received, without the word `Bearer`.")
public class OpenApiConfig {
    static final String BEARER_SCHEME = "bearerAuth";
    static final String DESCRIPTION = """
            Monthly training totals per trainer.

            ## Authentication
            Accespts toknes issued by gym-service.

            ## Errors
            Errors are returned as `application/problem+json`. `detail` explains what went wrong,
            and lists all violations when validation fails.
            """;
}
