package gym.dto.request;

import jakarta.validation.constraints.NotBlank;

public record Credentials(
        @NotBlank(message = "Username must not be blank.") String username,
        @NotBlank(message = "Password must not be blank.") String password) {
}
