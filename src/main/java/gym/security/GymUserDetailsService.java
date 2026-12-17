package gym.security;

import gym.repository.UserRepository;
import gym.service.mapper.GymMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GymUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;
    private final GymMapper gymMapper;

    public GymUserDetailsService(UserRepository userRepository, GymMapper gymMapper) {
        this.userRepository = userRepository;
        this.gymMapper = gymMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(gymMapper::toUserDetails)
                .orElseThrow(() -> new UsernameNotFoundException("User not found."));
    }
}
