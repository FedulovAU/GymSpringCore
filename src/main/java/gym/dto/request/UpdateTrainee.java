package gym.dto.request;

import gym.service.validation.MinTraineeAge;
import gym.service.validation.PersonName;

import java.time.LocalDate;

public record UpdateTrainee(
        long userId,
        @PersonName(field = "First name") String firstName,
        @PersonName(field = "Last name") String lastName,
        @MinTraineeAge LocalDate dateOfBirth,
        String address) {
}
