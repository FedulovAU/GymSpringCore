package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.data.TrainingEntity;
import gym.dto.request.TraineeTrainingsFilter;
import gym.dto.request.TrainerTrainingsFilter;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class TrainingRepository {

    private final SessionFactory sessionFactory;

    public TrainingRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public TrainingEntity save(TrainingEntity training) {
        sessionFactory.getCurrentSession().persist(training);
        return training;
    }

    public List<TrainingEntity> findTraineeTrainings(TraineeTrainingsFilter filter) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainingEntity t "
                                + "join fetch t.trainee te join fetch te.user teu "
                                + "join fetch t.trainer tr join fetch tr.user tru join fetch tr.specialization "
                                + "join fetch t.trainingType tt "
                                + "where teu.username = :traineeUsername "
                                + "and (cast(:from as LocalDateTime) is null or t.trainingDate >= :from) "
                                + "and (cast(:to as LocalDateTime) is null or t.trainingDate < :to) "
                                + "and (:trainerName is null or tru.firstName = :trainerName or tru.lastName = :trainerName) "
                                + "and (:trainingType is null or tt.trainingType = :trainingType) ",
                        TrainingEntity.class)
                .setParameter("traineeUsername", filter.traineeUsername())
                .setParameter("from", filter.fromStartOfDay())
                .setParameter("to", filter.toStartOfNextDay())
                .setParameter("trainerName", filter.trainerName())
                .setParameter("trainingType", filter.trainingType())
                .getResultList();
    }

    public List<TrainingEntity> findTrainerTrainings(TrainerTrainingsFilter filter) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainingEntity t "
                                + "join fetch t.trainee te join fetch te.user teu "
                                + "join fetch t.trainer tr join fetch tr.user tru join fetch tr.specialization "
                                + "join fetch t.trainingType "
                                + "where tru.username = :trainerUsername "
                                + "and (cast(:from as LocalDateTime) is null or t.trainingDate >= :from) "
                                + "and (cast(:to as LocalDateTime) is null or t.trainingDate < :to) "
                                + "and (:traineeName is null or teu.firstName = :traineeName or teu.lastName = :traineeName) ",
                        TrainingEntity.class)
                .setParameter("trainerUsername", filter.trainerUsername())
                .setParameter("from", filter.fromStartOfDay())
                .setParameter("to", filter.toStartOfNextDay())
                .setParameter("traineeName", filter.traineeName())
                .getResultList();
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
