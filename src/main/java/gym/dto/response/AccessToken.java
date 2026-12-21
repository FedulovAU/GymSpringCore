package gym.dto.response;

import gym.configuration.openapi.ApiDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;

public record AccessToken(
        @Schema(description = ApiDescriptions.ACCESS_TOKEN, example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,

        @Schema(description = ApiDescriptions.TOKEN_TYPE, example = "Bearer")
        String tokenType,

        @Schema(description = ApiDescriptions.EXPIRES_IN, example = "900")
        long expiresIn) {
}
