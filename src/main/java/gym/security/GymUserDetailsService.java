package gym.security;

import gym.repository.AuthenticationStateRepository;
import gym.repository.UserRepository;
import gym.service.mapper.GymMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GymUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;
    private final AuthenticationStateRepository authenticationStateRepository;
    private final GymMapper gymMapper;

    public GymUserDetailsService(
            UserRepository userRepository,
            AuthenticationStateRepository authenticationStateRepository,
            GymMapper gymMapper) {
        this.userRepository = userRepository;
        this.authenticationStateRepository = authenticationStateRepository;
        this.gymMapper = gymMapper;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public UserDetails loadUserByUsername(String username) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found."));
        var state = authenticationStateRepository.findByUserId(user.getId())
                .orElseThrow(() -> new UsernameNotFoundException("Authentication state not found."));
        return gymMapper.toUserDetails(user, state);
    }
}
