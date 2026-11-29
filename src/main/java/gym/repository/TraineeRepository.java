package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.Credentials;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TraineeRepository {

    private final SessionFactory sessionFactory;

    public TraineeRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public TraineeEntity save(TraineeEntity trainee) {
        sessionFactory.getCurrentSession().persist(trainee);
        return trainee;
    }

    public boolean matchesCredentials(Credentials credentials) {
        Long count = sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select count(t) from TraineeEntity t join t.user u "
                                + "where u.username = :username and u.password = :password and u.isActive = true",
                        Long.class)
                .setParameter("username", credentials.username())
                .setParameter("password", credentials.password())
                .getSingleResult();
        return count > 0;
    }

    public Optional<TraineeEntity> findByUsername(String username) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TraineeEntity t join fetch t.user u where u.username = :username",
                        TraineeEntity.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }

    public Optional<TraineeEntity> findById(Long id) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TraineeEntity t join fetch t.user u where t.id = :id",
                        TraineeEntity.class)
                .setParameter("id", id)
                .uniqueResultOptional();
    }

    public List<TrainerEntity> findTrainersNotAssigned(String traineeUsername) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select trainer from TrainerEntity trainer join fetch trainer.user join fetch trainer.specialization "
                                + "where trainer not in ("
                                + "select at from TraineeEntity trainee join trainee.trainers at "
                                + "where trainee.user.username = :traineeUsername)",
                        TrainerEntity.class)
                .setParameter("traineeUsername", traineeUsername)
                .getResultList();
    }

    public TraineeEntity update(TraineeEntity trainee) {
        return sessionFactory.getCurrentSession().merge(trainee);
    }

    public void delete(TraineeEntity trainee) {
        sessionFactory.getCurrentSession().remove(trainee);
    }
}
