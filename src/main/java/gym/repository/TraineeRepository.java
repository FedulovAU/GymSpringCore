package gym.repository;

import gym.data.TraineeEntity;
import gym.data.TrainerEntity;
import gym.dto.request.Credentials;
import org.hibernate.Session;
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
        Session session = sessionFactory.getCurrentSession();
        if (trainee.getId() == null && !session.contains(trainee)) {
            session.persist(trainee);
            return trainee;
        }
        return session.merge(trainee);
    }

    public Optional<Credentials> findCredentials(String username) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select new gym.dto.request.Credentials(u.username, u.password) "
                                + "from TraineeEntity t join t.user u "
                                + "where u.username = :username and u.isActive = true",
                        Credentials.class)
                .setParameter("username", username)
                .uniqueResultOptional();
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
                        "select trainer from TrainerEntity trainer join fetch trainer.user u "
                                + "join fetch trainer.specialization "
                                + "where u.isActive = true and trainer not in ("
                                + "select at from TraineeEntity trainee join trainee.trainers at "
                                + "where trainee.user.username = :traineeUsername)",
                        TrainerEntity.class)
                .setParameter("traineeUsername", traineeUsername)
                .getResultList();
    }

    public void delete(TraineeEntity trainee) {
        sessionFactory.getCurrentSession().remove(trainee);
    }
}
