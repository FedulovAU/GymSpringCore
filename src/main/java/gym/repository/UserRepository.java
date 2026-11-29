package gym.repository;

import gym.data.UserEntity;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserRepository {

    private final SessionFactory sessionFactory;

    public UserRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public UserEntity update(UserEntity user) {
        return sessionFactory.getCurrentSession().merge(user);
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