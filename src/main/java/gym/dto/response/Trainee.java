package gym.dto.response;

import java.time.LocalDate;
import java.util.List;

public record Trainee(
        long id,
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address,
        List<Trainer> trainers) {
}
