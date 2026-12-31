package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class TrainingSpecifications {

    private TrainingSpecifications() {
    }

    public static Specification<TrainingEntity> matching(TraineeTrainingsFilter filter) {
        return (training, query, cb) -> {
            fetchRelations(training);

            Join<TrainingEntity, TraineeEntity> trainingToTraineeJoin = training.join("trainee");
            Join<TraineeEntity, UserEntity> traineeToUserJoin = trainingToTraineeJoin.join("user");
            Join<TrainingEntity, TrainerEntity> trainingToTrainerJoin = training.join("trainer");
            Join<TrainerEntity, UserEntity> trainerToUserJoin = trainingToTrainerJoin.join("user");
            Join<TrainingEntity, TrainingTypeEntity> trainingToTypeJoin = training.join("trainingType");

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(traineeToUserJoin.get("username"), filter.traineeUsername()));

            LocalDateTime from = filter.fromStartOfDay();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(training.get("trainingDate"), from));
            }
            LocalDateTime to = filter.toStartOfNextDay();
            if (to != null) {
                predicates.add(cb.lessThan(training.get("trainingDate"), to));
            }
            if (filter.trainerName() != null) {
                Predicate firstName = cb.equal(trainerToUserJoin.get("firstName"), filter.trainerName());
                Predicate lastName = cb.equal(trainerToUserJoin.get("lastName"), filter.trainerName());
                predicates.add(cb.or(firstName, lastName));
            }
            if (filter.trainingType() != null) {
                predicates.add(cb.equal(trainingToTypeJoin.get("trainingType"), filter.trainingType()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<TrainingEntity> matching(TrainerTrainingsFilter filter) {
        return (training, query, cb) -> {
            fetchRelations(training);

            Join<TrainingEntity, TrainerEntity> trainingToTrainerJoin = training.join("trainer");
            Join<TrainerEntity, UserEntity> trainerToUserJoin = trainingToTrainerJoin.join("user");
            Join<TrainingEntity, TraineeEntity> trainingToTraineeJoin = training.join("trainee");
            Join<TraineeEntity, UserEntity> traineeToUserJoin = trainingToTraineeJoin.join("user");

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(trainerToUserJoin.get("username"), filter.trainerUsername()));

            LocalDateTime from = filter.fromStartOfDay();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(training.get("trainingDate"), from));
            }
            LocalDateTime to = filter.toStartOfNextDay();
            if (to != null) {
                predicates.add(cb.lessThan(training.get("trainingDate"), to));
            }
            if (filter.traineeName() != null) {
                Predicate firstName = cb.equal(traineeToUserJoin.get("firstName"), filter.traineeName());
                Predicate lastName = cb.equal(traineeToUserJoin.get("lastName"), filter.traineeName());
                predicates.add(cb.or(firstName, lastName));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void fetchRelations(Root<TrainingEntity> training) {
        training.fetch("trainee").fetch("user");
        Fetch<TrainingEntity, TrainerEntity> trainerFetch = training.fetch("trainer");
        trainerFetch.fetch("user");
        trainerFetch.fetch("specialization");
        training.fetch("trainingType");
    }
}
