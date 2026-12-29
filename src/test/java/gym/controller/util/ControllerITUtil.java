package gym.controller.util;

import gym.dto.request.AddTraining;
import gym.dto.request.CreateTrainee;
import gym.dto.request.UpdateTrainee;
import gym.dto.response.Trainee;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.Training;
import gym.dto.response.Trainings;
import gym.enums.Role;
import gym.enums.TrainingType;
import gym.security.TokenClaims;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

public final class ControllerITUtil {
    private ControllerITUtil() {
    }

    public static CreateTrainee buildCreateTrainee(){
        return new CreateTrainee(
                "John",
                "Smith",
                LocalDate.of(1990, 1, 1),
                "street 1");
    }

    public static UpdateTrainee buildUpdateTrainee(){
        return new UpdateTrainee(
                "John",
                "Smith",
                LocalDate.of(1990, 1, 1),
                "street 1");
    }

    public static Trainer buildTrainer(long id){
        return new Trainer(id,
                "Tom_Ford",
                "Tom",
                "Ford",
                TrainingType.CROSSFIT,
                null);
    }

    public static Trainer buildTrainer(long id, String username, Trainee... trainees){
        var bits = username.split("_");
        var firstName = bits[0];
        var lastName = bits[1];
        return new Trainer(
                id,
                username,
                firstName,
                lastName,
                TrainingType.CROSSFIT,
                Arrays.stream(trainees).toList());
    }

    public static Trainee buildTrainee(long id){
        return new Trainee(
                id,
                "John_Smith",
                "John",
                "Smith",
                LocalDate.of(1990, 1, 1),
                "street 1",
                List.of());
    }

    public static Trainee buildTrainee(long id, Trainer... trainers){
        return new Trainee(
                id,
                "John_Smith",
                "John",
                "Smith",
                LocalDate.of(1990, 1, 1),
                "street 1",
                Arrays.stream(trainers).toList());
    }

    public static Trainee buildTrainee(long id, String username){
        var bits = username.split("_");
        var firstName = bits[0];
        var lastname = bits[1];
        return new Trainee(
                id,
                username,
                firstName,
                lastname,
                LocalDate.of(1990, 1, 1),
                "street 1",
                List.of());
    }

    public static Training buildTraining(long id, Trainee trainee, Trainer trainer){
        return new Training(
                id,
                trainee,
                trainer,
                "Die trying",
                TrainingType.CROSSFIT,
                LocalDateTime.now(),
                60);
    }

    public static Trainings buildTrainings(Training... trainings){
        return new Trainings(Arrays.stream(trainings).toList());
    }

    public static Trainers buildTrainers(Trainer... trainers){
        return new Trainers(Arrays.stream(trainers).toList());
    }

    public static AddTraining buildTrainingRequest(long traineeId, long trainerId) {
        return new AddTraining(
                traineeId,
                trainerId,
                "Die trying",
                LocalDateTime.now().plusDays(1),
                60
        );
    }


    public static RequestPostProcessor authenticatedTrainee(long id) {
        return jwt()
                .jwt(token -> token.subject(String.valueOf(id)))
                .authorities(new SimpleGrantedAuthority("ROLE_TRAINEE"));
    }

    public static RequestPostProcessor authenticatedTrainer(long id) {
        return jwt()
                .jwt(token -> token.subject(String.valueOf(id)))
                .authorities(new SimpleGrantedAuthority("ROLE_TRAINER"));
    }

    public static JwtEncoderParameters accessTokenParams(long userId, int version, Role role) {
        var issuedAt = Instant.now();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var claims = JwtClaimsSet.builder()
                .subject(String.valueOf(userId))
                .claim(TokenClaims.ROLE, role.name())
                .claim(TokenClaims.TOKEN_VERSION, version)
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(Duration.ofMinutes(15)))
                .build();

        return JwtEncoderParameters.from(header, claims);
    }
}
