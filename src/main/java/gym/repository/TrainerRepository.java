package gym.repository;

import gym.data.TrainerEntity;
import gym.dto.request.Credentials;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public class TrainerRepository {

    private final SessionFactory sessionFactory;

    public TrainerRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public TrainerEntity save(TrainerEntity trainer) {
        Session session = sessionFactory.getCurrentSession();
        if (trainer.getId() == null && !session.contains(trainer)) {
            session.persist(trainer);
            return trainer;
        }
        return session.merge(trainer);
    }

    public Optional<Credentials> findCredentials(String username) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select new gym.dto.request.Credentials(u.username, u.password) "
                                + "from TrainerEntity t join t.user u "
                                + "where u.username = :username and u.isActive = true",
                        Credentials.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }

    public Optional<TrainerEntity> findByUsername(String username) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainerEntity t join fetch t.user u join fetch t.specialization "
                                + "where u.username = :username",
                        TrainerEntity.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }

    public Optional<TrainerEntity> findById(Long id) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainerEntity t join fetch t.user u join fetch t.specialization "
                                + "where t.id = :id",
                        TrainerEntity.class)
                .setParameter("id", id)
                .uniqueResultOptional();
    }

    public List<TrainerEntity> findAllByIds(Set<Long> ids) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select t from TrainerEntity t join fetch t.user join fetch t.specialization "
                                + "where t.id in :ids",
                        TrainerEntity.class)
                .setParameter("ids", ids)
                .getResultList();
    }
}
