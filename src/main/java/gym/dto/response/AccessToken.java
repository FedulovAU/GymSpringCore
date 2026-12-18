package gym.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record AccessToken(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9...") String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(description = "Token lifetime in seconds.", example = "900") long expiresIn) {
}
