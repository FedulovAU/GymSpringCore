package gym.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record Credentials(
        @Schema(example = "John_Smith")
        @NotBlank(message = "Username must not be blank.") String username,
        @Schema(description = "Passwords of the seed users are in `README.md`.")
        @NotBlank(message = "Password must not be blank.") String password) {
}
