package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.data.TrainingTypeEntity;
import gym.data.UserEntity;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TrainingRepository {

    private final SessionFactory sessionFactory;

    public TrainingRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public TrainingEntity save(TrainingEntity training) {
        Session session = sessionFactory.getCurrentSession();
        if (training.getId() == null && !session.contains(training)) {
            session.persist(training);
            return training;
        }
        return session.merge(training);
    }

    public List<TrainingEntity> findTraineeTrainings(TraineeTrainingsFilter filter) {
        Session session = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<TrainingEntity> query = cb.createQuery(TrainingEntity.class);

        Root<TraineeEntity> trainee = query.from(TraineeEntity.class);
        Join<TraineeEntity, UserEntity> traineeToUserJoin = trainee.join("user");
        Join<TraineeEntity, TrainingEntity> traineeToTrainingsJoin = trainee.join("trainings");

        Join<TrainingEntity, TrainerEntity> trainingToTrainerJoin = traineeToTrainingsJoin.join("trainer");
        Join<TrainerEntity, UserEntity> trainerToUserJoin = trainingToTrainerJoin.join("user");
        Join<TrainingEntity, TrainingTypeEntity> trainingToSpecializationJoin = traineeToTrainingsJoin.join("trainingType");

        Fetch<TrainingEntity, TrainerEntity> trainerFetch = traineeToTrainingsJoin.fetch("trainer");
        trainerFetch.fetch("user");
        trainerFetch.fetch("specialization");
        traineeToTrainingsJoin.fetch("trainingType");

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(traineeToUserJoin.get("username"), filter.traineeUsername()));

        LocalDateTime from = filter.fromStartOfDay();
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(traineeToTrainingsJoin.get("trainingDate"), from));
        }
        LocalDateTime to = filter.toStartOfNextDay();
        if (to != null) {
            predicates.add(cb.lessThan(traineeToTrainingsJoin.get("trainingDate"), to));
        }
        if (filter.trainerName() != null) {
            Predicate firstName = cb.equal(trainerToUserJoin.get("firstName"), filter.trainerName());
            Predicate lastName = cb.equal(trainerToUserJoin.get("lastName"), filter.trainerName());
            predicates.add(cb.or(firstName, lastName));
        }
        if (filter.trainingType() != null) {
            predicates.add(cb.equal(trainingToSpecializationJoin.get("trainingType"), filter.trainingType()));
        }

        query.select(traineeToTrainingsJoin).where(predicates.toArray(new Predicate[0]));
        return session.createQuery(query).getResultList();
    }

    public List<TrainingEntity> findTrainerTrainings(TrainerTrainingsFilter filter) {
        Session session = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<TrainingEntity> query = cb.createQuery(TrainingEntity.class);

        Root<TrainingEntity> training = query.from(TrainingEntity.class);
        Join<TrainingEntity, TrainerEntity> trainingToTrainerJoin = training.join("trainer");
        Join<TrainerEntity, UserEntity> trainerToUserJoin = trainingToTrainerJoin.join("user");
        Join<TrainingEntity, TraineeEntity> trainingToTraineeJoin = training.join("trainee");
        Join<TraineeEntity, UserEntity> traineeToUserJoin = trainingToTraineeJoin.join("user");

        Fetch<TrainingEntity, TraineeEntity> traineeFetch = training.fetch("trainee");
        traineeFetch.fetch("user");
        Fetch<TrainingEntity, TrainerEntity> trainerFetch = training.fetch("trainer");
        trainerFetch.fetch("user");
        trainerFetch.fetch("specialization");
        training.fetch("trainingType");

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

        query.select(training).where(predicates.toArray(new Predicate[0]));
        return session.createQuery(query).getResultList();
    }

    public List<TrainingEntity> findAllByTrainee(TraineeEntity trainee) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainingEntity t "
                                + "join fetch t.trainee te join fetch te.user "
                                + "join fetch t.trainer tr join fetch tr.user join fetch tr.specialization "
                                + "join fetch t.trainingType "
                                + "where t.trainee = :trainee",
                        TrainingEntity.class)
                .setParameter("trainee", trainee)
                .getResultList();
    }

    public List<TrainingEntity> findAllByTrainer(TrainerEntity trainer) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainingEntity t "
                                + "join fetch t.trainee te join fetch te.user "
                                + "join fetch t.trainer tr join fetch tr.user join fetch tr.specialization "
                                + "join fetch t.trainingType "
                                + "where t.trainer = :trainer",
                        TrainingEntity.class)
                .setParameter("trainer", trainer)
                .getResultList();
    }
}
