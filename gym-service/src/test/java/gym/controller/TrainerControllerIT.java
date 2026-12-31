package gym.controller;

import gym.controller.util.ControllerITUtil;
import gym.controller.util.RawRequestBodyUtil;
import gym.dto.request.ChangePassword;
import gym.dto.request.CreateTrainer;
import gym.dto.request.TrainerTrainingsFilter;
import gym.dto.request.UpdateTrainer;
import gym.dto.response.Trainer;
import gym.dto.response.Trainers;
import gym.dto.response.Trainings;
import gym.enums.TrainingType;
import gym.integration.ControllerIT;
import gym.security.ActiveTokenValidator;
import gym.security.GymUserDetailsService;
import gym.security.TrainerAuthChecks;
import gym.service.TrainerService;
import gym.service.TrainingService;
import gym.service.exception.CannotRegisterTrainerException;
import gym.service.exception.NotProfileOwnerException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(TrainerController.class)
@MockitoBean(types = {
        TrainerService.class,
        TrainingService.class,
        TrainerAuthChecks.class,
        ActiveTokenValidator.class,
        GymUserDetailsService.class
})
@ControllerIT
public class TrainerControllerIT {
    private final MockMvcTester mockMvc;
    private final JsonMapper jsonMapper;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final TrainerAuthChecks trainerAuthChecks;

    public TrainerControllerIT(MockMvcTester mockMvcTester,
                               JsonMapper jsonMapper,
                               TrainerService trainerService,
                               TrainingService trainingService,
                               TrainerAuthChecks trainerAuthChecks){
        this.mockMvc = mockMvcTester;
        this.jsonMapper = jsonMapper;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.trainerAuthChecks = trainerAuthChecks;
    }

    @Test
    void create_validCreateTrainerRequest_returnsCreatedTrainer(){
        var createTrainerRequest = new CreateTrainer("Anna", "Lee", TrainingType.CROSSFIT);
        var expectedResponse = ControllerITUtil.buildTrainer(20L);

        when(trainerService.createTrainer(createTrainerRequest))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(createTrainerRequest));

        assertThat(request)
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().convertTo(Trainer.class).isEqualTo(expectedResponse);

        var captor = ArgumentCaptor.forClass(CreateTrainer.class);
        verify(trainerService).createTrainer(captor.capture());
        assertThat(captor.getValue()).isEqualTo(createTrainerRequest);
    }

    @Test
    void create_anotherUserWithSameUsernameAddedConcurrently_conflictError(){
        var createTrainerRequest = new CreateTrainer("Anna", "Lee", TrainingType.CROSSFIT);

        when(trainerService.createTrainer(createTrainerRequest))
                .thenThrow(new CannotRegisterTrainerException("Cannot register trainer", new RuntimeException()));

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(createTrainerRequest));

        assertThat(request).hasStatus(HttpStatus.CONFLICT);
        verify(trainerService).createTrainer(createTrainerRequest);
    }

    @Test
    void getProfile_existingUsername_returnsExistedTrainer(){
        var username = "Anna_Lee";

        var expectedResponse = ControllerITUtil.buildTrainer(20L, username, ControllerITUtil.buildTrainee(10L));
        when(trainerService.findByUsername(username))
                .thenReturn(Optional.of(expectedResponse));

        var request = mockMvc.method(HttpMethod.GET)
                .uri("/trainers?username=" + username)
                .contentType(MediaType.APPLICATION_JSON)
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainer.class).isEqualTo(expectedResponse);

        verify(trainerService).findByUsername(username);
    }

    @Test
    void getProfile_nonExistingTrainerUsername_notFoundError(){
        var username = "Anna_Lee";

        when(trainerService.findByUsername(username))
                .thenReturn(Optional.empty());

        var request = mockMvc.method(HttpMethod.GET)
                .uri("/trainers?username=" + username)
                .contentType(MediaType.APPLICATION_JSON)
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request).hasStatus(HttpStatus.NOT_FOUND);
        verify(trainerService).findByUsername(username);
    }

    @Test
    void update_validRequest_returnedUpdatedTrainer() {
        var userId = 1L;
        var trainerId = 20L;

        var updateRequest = new UpdateTrainer("Anna", "Lee", TrainingType.BODY_BUILDING);
        var expectedResponse = ControllerITUtil.buildTrainer(trainerId);

        when(trainerService.updateTrainer(userId, trainerId, updateRequest))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.PUT)
                .uri("/trainers/" + trainerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(updateRequest))
                .with(ControllerITUtil.authenticatedTrainer(userId));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainer.class).isEqualTo(expectedResponse);

        verify(trainerAuthChecks).checkOwner(trainerId, userId);
        verify(trainerService).updateTrainer(userId, trainerId, updateRequest);
    }

    @ParameterizedTest
    @MethodSource("buildInvalidUpdateTrainerRequests")
    void update_invalidRequest_badRequestError(String rawInvalidRequest) {
        var request = mockMvc.method(HttpMethod.PUT)
                .uri("/trainers/20")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawInvalidRequest)
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(trainerAuthChecks);
        verifyNoInteractions(trainerService);
    }

    @Test
    void changePassword_existingTrainer_returnsOk() {
        var userId = 1L;
        var trainerId = 20L;

        var changePassword = new ChangePassword("Secret123!", "Secret555!");

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainers/" + trainerId + "/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(changePassword))
                .with(ControllerITUtil.authenticatedTrainer(userId));

        assertThat(request).hasStatus(HttpStatus.OK);

        verify(trainerAuthChecks).checkOwner(trainerId, userId);
        verify(trainerService).changePassword(userId, trainerId, changePassword);
    }

    @Test
    void changePassword_noAuthToken_unauthorizedError() {
        var changePassword = new ChangePassword("Secret123!", "Secret555!");

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainers/20/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(changePassword));

        assertThat(request).hasStatus(HttpStatus.UNAUTHORIZED);

        verifyNoInteractions(trainerAuthChecks);
        verifyNoInteractions(trainerService);
    }

    @Test
    void switchActive_existingTrainer_returnsOk() {
        var userId = 1L;
        var trainerId = 20L;

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainers/" + trainerId + "/switch-active")
                .with(ControllerITUtil.authenticatedTrainer(userId));

        assertThat(request).hasStatus(HttpStatus.OK);

        verify(trainerAuthChecks).checkOwner(trainerId, userId);
        verify(trainerService).switchActive(userId, trainerId);
    }

    @Test
    void switchActive_userIdAndTrainerIdDontBelongToSameUser_forbiddenError() {
        var userId = 1L;
        var trainerId = 20L;

        doThrow(new NotProfileOwnerException("Only the owner can change or delete this profile."))
                .when(trainerAuthChecks).checkOwner(trainerId, userId);

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainers/" + trainerId + "/switch-active")
                .with(ControllerITUtil.authenticatedTrainer(userId));

        assertThat(request).hasStatus(HttpStatus.FORBIDDEN);

        verify(trainerAuthChecks).checkOwner(trainerId, userId);
        verifyNoInteractions(trainerService);
    }

    @Test
    void getNotAssignedToTrainee_existingTrainee_returnsNotAssignedTrainers() {
        var traineeUsername = "John_Smith";

        var expectedResponse = ControllerITUtil.buildTrainers(
                ControllerITUtil.buildTrainer(20L),
                ControllerITUtil.buildTrainer(21L)
        );

        when(trainerService.getTrainersNotAssignedToTrainee(traineeUsername))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.GET)
                .uri("/trainers/not-assigned?traineeUsername=" + traineeUsername)
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainers.class).isEqualTo(expectedResponse);

        verify(trainerService).getTrainersNotAssignedToTrainee(traineeUsername);
    }

    @Test
    void getNotAssignedToTrainee_userHasTraineeRole_forbiddenError() {
        var request = mockMvc.method(HttpMethod.GET)
                .uri("/trainers/not-assigned?traineeUsername=John_Smith")
                .with(ControllerITUtil.authenticatedTrainee(1L));

        assertThat(request).hasStatus(HttpStatus.FORBIDDEN);
        verifyNoInteractions(trainerService);
    }

    @Test
    void getTrainings_validFilter_returnsTrainings() {
        var username = "Anna_Lee";

        var filter = new TrainerTrainingsFilter(
                username,
                null,
                null,
                null
        );

        var expectedTrainer = ControllerITUtil.buildTrainer(20L, username);
        var expectedResponse = ControllerITUtil.buildTrainings(
                ControllerITUtil.buildTraining(
                        100L,
                        ControllerITUtil.buildTrainee(10L),
                        expectedTrainer
                ),
                ControllerITUtil.buildTraining(
                        101L,
                        ControllerITUtil.buildTrainee(11L),
                        expectedTrainer
                )
        );

        when(trainingService.getTrainerTrainings(filter))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainers/trainings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(filter))
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainings.class).isEqualTo(expectedResponse);

        verify(trainingService).getTrainerTrainings(filter);
    }

    @ParameterizedTest
    @MethodSource("buildInvalidTrainerTrainingFilters")
    void getTrainings_invalidFilter_badRequestError(String rawInvalidFilter) {
        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainers/trainings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawInvalidFilter)
                .with(ControllerITUtil.authenticatedTrainer(1L));

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(trainingService);
    }

    private static List<String> buildInvalidTrainerTrainingFilters() {
        return RawRequestBodyUtil.buildInvalidTrainerTrainingFilters();
    }

    private static List<String> buildInvalidUpdateTrainerRequests() {
        return RawRequestBodyUtil.buildInvalidUpdateTrainerRequests();
    }
}
