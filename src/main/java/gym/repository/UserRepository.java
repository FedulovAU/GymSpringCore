package gym.repository;

import gym.data.UserEntity;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class UserRepository {

    private final SessionFactory sessionFactory;

    public UserRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public UserEntity save(UserEntity user) {
        Session session = sessionFactory.getCurrentSession();
        if (user.getId() == null && !session.contains(user)) {
            session.persist(user);
            return user;
        }
        return session.merge(user);
    }

    @Transactional(readOnly = true)
    public Optional<UserEntity> findByUsername(String username) {
        return sessionFactory.getCurrentSession()
                .createSelectionQuery("select u from UserEntity u where u.username = :username", UserEntity.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }

    public Optional<Integer> findMaxUsernameSuffix(String baseUsername) {
        Integer maxSuffix = sessionFactory.getCurrentSession()
                .createSelectionQuery(
                        "select max(u.usernameSuffix) from UserEntity u where u.baseUsername = :baseUsername",
                        Integer.class)
                .setParameter("baseUsername", baseUsername)
                .getSingleResult();
        return Optional.ofNullable(maxSuffix);
    }
}