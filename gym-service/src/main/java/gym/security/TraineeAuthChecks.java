package gym.security;

import gym.service.TraineeService;
import gym.service.exception.NotProfileOwnerException;
import org.springframework.stereotype.Component;

@Component
public class TraineeAuthChecks {
    private final TraineeService traineeService;

    public TraineeAuthChecks(TraineeService traineeService) {
        this.traineeService = traineeService;
    }

    public void checkOwner(long traineeId, long userId) {
        if (traineeService.getUserId(traineeId) != userId) {
            throw new NotProfileOwnerException("Only the owner can change or delete this profile.");
        }
    }

    public void checkOwnerByUsername(String username, long userId) {
        if (traineeService.getUserIdByUsername(username) != userId) {
            throw new NotProfileOwnerException("Only the owner can change or delete this profile.");
        }
    }
}
