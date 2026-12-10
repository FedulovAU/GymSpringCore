package gym.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import gym.service.validation.MinTraineeAge;
import gym.service.validation.PersonName;
import jakarta.validation.constraints.AssertTrue;

import java.time.LocalDate;

public record UpdateTrainee(
        @PersonName(field = "First name") String firstName,
        @PersonName(field = "Last name") String lastName,
        @MinTraineeAge LocalDate dateOfBirth,
        String address) {

    @JsonIgnore
    @AssertTrue(message = "Address must not be blank.")
    public boolean isAddressNullOrNotBlank() {
        return address == null || !address.isBlank();
    }
}
