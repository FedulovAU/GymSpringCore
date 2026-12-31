package gym.controller;

import gym.configuration.filters.TraceIdFilter;
import gym.controller.util.ControllerITUtil;
import gym.controller.util.RawRequestBodyUtil;
import gym.dto.request.*;
import gym.dto.response.Trainee;
import gym.dto.response.Trainings;
import gym.integration.ControllerIT;
import gym.security.ActiveTokenValidator;
import gym.security.GymUserDetailsService;
import gym.security.TraineeAuthChecks;
import gym.service.TraineeService;
import gym.service.TrainingService;
import gym.service.exception.CannotRegisterTraineeException;
import gym.service.exception.NotProfileOwnerException;
import gym.service.exception.ProfileNotFoundException;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@WebMvcTest(TraineeController.class)
@MockitoBean(types = {
        TraineeService.class,
        TrainingService.class,
        TraineeAuthChecks.class,
        ActiveTokenValidator.class,
        GymUserDetailsService.class
})
@ControllerIT
public class TraineeControllerIT {
    private final MockMvcTester mockMvc;
    private final JsonMapper jsonMapper;
    private final TraineeService traineeService;
    private final TrainingService trainingService;
    private final TraineeAuthChecks traineeAuthChecks;

    public TraineeControllerIT(MockMvcTester mockMvcTester,
                               JsonMapper jsonMapper,
                               TraineeService traineeService,
                               TrainingService trainingService,
                               TraineeAuthChecks traineeAuthChecks){
        this.mockMvc = mockMvcTester;
        this.jsonMapper = jsonMapper;
        this.traineeService = traineeService;
        this.trainingService = trainingService;
        this.traineeAuthChecks = traineeAuthChecks;
    }

    @Test
    void create_validCreateTraineeRequest_returnsCreatedTrainee(){
        var createTraineeRequest = ControllerITUtil.buildCreateTrainee();
        var expectedResponse = ControllerITUtil.buildTrainee(1L);

        when(traineeService.createTrainee(createTraineeRequest))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(createTraineeRequest));

        assertThat(request)
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().convertTo(Trainee.class).isEqualTo(expectedResponse);

        var captor = ArgumentCaptor.forClass(CreateTrainee.class);
        verify(traineeService).createTrainee(captor.capture());
        assertThat(captor.getValue()).isEqualTo(createTraineeRequest);
    }

    @Test
    void create_anotherUserWithSameUsernameAddedConcurrently_conflictError(){
        var createTraineeRequest = ControllerITUtil.buildCreateTrainee();

        when(traineeService.createTrainee(createTraineeRequest))
                .thenThrow(new CannotRegisterTraineeException("Cannot register trainee", new RuntimeException()));

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(createTraineeRequest));

        assertThat(request).hasStatus(HttpStatus.CONFLICT);
        verify(traineeService).createTrainee(createTraineeRequest);
    }

    @Test
    void getProfile_existingUsername_returnsExistedTrainee(){
        var username = "John_Smith";
        var userId = 1L;

        var expectedResponse = ControllerITUtil.buildTrainee(userId, username);
        when(traineeService.findByUsername(username))
                .thenReturn(Optional.of(expectedResponse));

        var request = mockMvc.method(HttpMethod.GET)
                .uri("/trainees?username=" + username)
                .contentType(MediaType.APPLICATION_JSON)
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainee.class).isEqualTo(expectedResponse);

        verify(traineeService).findByUsername(username);
    }

    @Test
    void getProfile_nonExistingTraineeId_notFoundError(){
        var username = "John_Smith";
        var userId = 1L;

        when(traineeService.findByUsername(username))
                .thenReturn(Optional.empty());

        var request = mockMvc.method(HttpMethod.GET)
                .uri("/trainees?username=" + username)
                .contentType(MediaType.APPLICATION_JSON)
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.NOT_FOUND);
        verify(traineeService).findByUsername(username);
    }

    @Test
    void update_validRequest_returnedUpdatedTrainee() {
        var userId = 1L;
        var traineeId = 10L;

        var updateRequest = ControllerITUtil.buildUpdateTrainee();
        var expectedResponse = ControllerITUtil.buildTrainee(traineeId);

        when(traineeService.updateTrainee(userId, traineeId, updateRequest))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.PUT)
                .uri("/trainees/" + traineeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(updateRequest))
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainee.class).isEqualTo(expectedResponse);

        verify(traineeAuthChecks).checkOwner(traineeId, userId);
        verify(traineeService).updateTrainee(userId, traineeId, updateRequest);
    }

    @ParameterizedTest
    @MethodSource("buildInvalidUpdateTraineeRequests")
    void update_invalidRequest_badRequestError(String rawInvalidRequest) {
        var userId = 1L;
        var traineeId = 10L;

        var request = mockMvc.method(HttpMethod.PUT)
                .uri("/trainees/" + traineeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawInvalidRequest)
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(traineeAuthChecks);
        verifyNoInteractions(traineeService);
    }

    @Test
    void delete_existingTrainee_returnsNoContent() {
        var userId = 1L;
        var username = "John_Smith";
        var traceId = "11111111-2222-3333-4444-555555555555";

        var request = mockMvc.method(HttpMethod.DELETE)
                .uri("/trainees?username=" + username)
                .header(TraceIdFilter.TRACE_ID_HEADER, traceId)
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.NO_CONTENT);

        verify(traineeAuthChecks).checkOwnerByUsername(username, userId);
        verify(traineeService).deleteProfile(anyString(), eq(traceId), eq(userId), eq(username));
    }

    @Test
    void delete_userIdAndUsernameDontBelongToSameUser_forbiddenError() {
        var userId = 1L;
        var username = "John_Smith";

        doThrow(new NotProfileOwnerException("Only the owner can change or delete this profile."))
                .when(traineeAuthChecks).checkOwnerByUsername(username, userId);


        var request = mockMvc.method(HttpMethod.DELETE)
                .uri("/trainees?username=" + username)
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.FORBIDDEN);

        verify(traineeAuthChecks).checkOwnerByUsername(username, userId);
        verifyNoInteractions(traineeService);
    }

    @Test
    void changePassword_existingTrainee_returnsOk() {
        var userId = 1L;
        var traineeId = 10L;
        var oldPassword = "Secret123!";
        var newPassword = "Secret555!";

        var changePassword = new ChangePassword(oldPassword, newPassword);

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainees/" + traineeId + "/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(changePassword))
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.OK);

        verify(traineeAuthChecks).checkOwner(traineeId, userId);
        verify(traineeService).changePassword(userId, traineeId, changePassword);
    }

    @Test
    void changePassword_noAuthToken_unauthorizedError() {
        var traineeId = 10L;

        var changePassword = new ChangePassword("Secret123!", "Secret1234!");

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainees/" + traineeId + "/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(changePassword));

        assertThat(request).hasStatus(HttpStatus.UNAUTHORIZED);

        verifyNoInteractions(traineeAuthChecks);
        verifyNoInteractions(traineeService);
    }

    @Test
    void updateAssignedTrainers_existingTraineeAndTrainer_returnsUpdatedTraineeWithAssignedTrainers() {
        var userId = 1L;
        var traineeId = 10L;

        var trainerId1 = 20L;
        var trainerId2 = 21L;

        var updateRequest = new UpdateAssignedTrainers(Set.of(trainerId1, trainerId2));
        var expectedResponse = ControllerITUtil.buildTrainee(
                traineeId,
                ControllerITUtil.buildTrainer(trainerId1),
                ControllerITUtil.buildTrainer(trainerId2)
        );

        when(traineeService.updateAssignedTrainers(userId, traineeId, updateRequest))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainees/" + traineeId + "/trainers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(updateRequest))
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainee.class).isEqualTo(expectedResponse);

        verify(traineeAuthChecks).checkOwner(traineeId, userId);
        verify(traineeService).updateAssignedTrainers(userId, traineeId, updateRequest);
    }

    @Test
    void updateAssignedTrainers_trainerDoesNotExist_notFoundError() {
        var userId = 1L;
        var traineeId = 10L;

        var trainerId1 = 20L;
        var updateRequest = new UpdateAssignedTrainers(Set.of(trainerId1));


        when(traineeService.updateAssignedTrainers(userId, traineeId, updateRequest))
                .thenThrow(new ProfileNotFoundException("Trainer not found."));

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainees/" + traineeId + "/trainers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(updateRequest))
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.NOT_FOUND);
        verify(traineeService).updateAssignedTrainers(userId, traineeId, updateRequest);
    }

    @Test
    void switchActive_existingTrainee_returnsUpdatedActiveStatus() {
        var userId = 1L;
        var traineeId = 10L;

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainees/" + traineeId + "/switch-active")
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.OK);

        verify(traineeAuthChecks).checkOwner(traineeId, userId);
        verify(traineeService).switchActive(userId, traineeId);
    }

    @Test
    void switchActive_userHasTrainerRole_forbiddenError() {
        var userId = 1L;
        var traineeId = 10L;

        var request = mockMvc.method(HttpMethod.PATCH)
                .uri("/trainees/" + traineeId + "/switch-active")
                .with(ControllerITUtil.authenticatedTrainer(userId));

        assertThat(request).hasStatus(HttpStatus.FORBIDDEN);

        verifyNoInteractions(traineeAuthChecks);
        verifyNoInteractions(traineeService);
    }

    @Test
    void getTrainings_validFilter_returnsTrainings() {
        var userId = 1L;
        var username = "John_Smith";

        var filter = new TraineeTrainingsFilter(
                username,
                null,
                null,
                null,
                null
        );

        var expectedTrainee = ControllerITUtil.buildTrainee(10L, username);
        var expectedResponse = ControllerITUtil.buildTrainings(
                ControllerITUtil.buildTraining(
                        100L,
                        expectedTrainee,
                        ControllerITUtil.buildTrainer(20L)
                ),
                ControllerITUtil.buildTraining(
                        101L,
                        expectedTrainee,
                        ControllerITUtil.buildTrainer(21L)
                )
        );

        when(trainingService.getTraineeTrainings(filter))
                .thenReturn(expectedResponse);

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainees/trainings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(filter))
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request)
                .hasStatus(HttpStatus.OK)
                .bodyJson().convertTo(Trainings.class).isEqualTo(expectedResponse);

        verify(trainingService).getTraineeTrainings(filter);
    }

    @ParameterizedTest
    @MethodSource("buildInvalidTraineeTrainingFilters")
    void getTrainings_invalidFilter_badRequestError(String rawInvalidFilter) {
        var userId = 1L;

        var request = mockMvc.method(HttpMethod.POST)
                .uri("/trainees/trainings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawInvalidFilter)
                .with(ControllerITUtil.authenticatedTrainee(userId));

        assertThat(request).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(trainingService);
    }

    private static List<String> buildInvalidTraineeTrainingFilters() {
        return RawRequestBodyUtil.buildInvalidTraineeTrainingFilters();
    }

    private static List<String> buildInvalidUpdateTraineeRequests() {
        return RawRequestBodyUtil.buildInvalidUpdateTraineeRequests();
    }
}
