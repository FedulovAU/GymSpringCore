package gym.dto.request;

import java.time.LocalDate;

public record UpdateTrainee(
        long userId,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address) {
}
