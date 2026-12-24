package gym.security;

import gym.service.TrainerService;
import gym.service.exception.NotProfileOwnerException;
import org.springframework.stereotype.Component;

@Component
public class TrainerAuthChecks {
    private final TrainerService trainerService;

    public TrainerAuthChecks(TrainerService trainerService) {
        this.trainerService = trainerService;
    }

    public void checkOwner(long trainerId, long userId) {
        if (trainerService.getUserId(trainerId) != userId) {
            throw new NotProfileOwnerException("Only the owner can change or delete this profile.");
        }
    }
}
