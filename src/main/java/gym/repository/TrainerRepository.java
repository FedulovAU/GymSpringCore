package gym.repository;

import gym.data.TrainerEntity;
import gym.dto.request.Credentials;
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
        sessionFactory.getCurrentSession().persist(trainer);
        return trainer;
    }

    public boolean matchesCredentials(Credentials credentials) {
        Long count = sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select count(t) from TrainerEntity t join t.user u "
                                + "where u.username = :username and u.password = :password and u.isActive = true",
                        Long.class)
                .setParameter("username", credentials.username())
                .setParameter("password", credentials.password())
                .getSingleResult();
        return count > 0;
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

    public TrainerEntity update(TrainerEntity trainer) {
        return sessionFactory.getCurrentSession().merge(trainer);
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
