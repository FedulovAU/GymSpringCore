package gym.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import gym.configuration.openapi.description.RequestDescriptions;
import gym.configuration.openapi.description.SharedDescriptions;
import gym.service.validation.MinTraineeAge;
import gym.service.validation.PersonName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;

import java.time.LocalDate;

public record CreateTrainee(
        @Schema(description = RequestDescriptions.FIRST_NAME,
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "Emily")
        @PersonName(field = "First name")
        String firstName,

        @Schema(description = RequestDescriptions.LAST_NAME,
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "Carter")
        @PersonName(field = "Last name")
        String lastName,

        @Schema(description = SharedDescriptions.BIRTH_DATE, example = "1999-04-12")
        @MinTraineeAge
        LocalDate dateOfBirth,

        @Schema(description = RequestDescriptions.ADDRESS, example = "9 Maple St")
        String address) {

    @JsonIgnore
    @AssertTrue(message = "Address must not be blank.")
    public boolean isAddressNullOrNotBlank() {
        return address == null || !address.isBlank();
    }
}
