package gym.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record AccessToken(
        @Schema(description = "JWT to send in the `Authorization` header.", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,

        @Schema(description = "Authentication scheme of the token.", example = "Bearer")
        String tokenType,

        @Schema(description = "Token lifetime in seconds.", example = "900")
        long expiresIn) {
}
