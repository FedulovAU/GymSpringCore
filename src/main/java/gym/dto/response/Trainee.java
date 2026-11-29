package gym.dto.response;

import java.time.LocalDate;

public record Trainee(
        long id,
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address) {
}
