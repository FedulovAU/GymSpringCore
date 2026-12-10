package gym.service.validation;

import gym.controller.CredentialsArgumentResolver;
import gym.data.UserEntity;
import gym.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EnsureNewPasswordValidator implements ConstraintValidator<EnsureNewPassword, String> {
    private final UserRepository userRepository;
    private final HttpServletRequest request;

    public EnsureNewPasswordValidator(UserRepository userRepository, HttpServletRequest request) {
        this.userRepository = userRepository;
        this.request = request;
    }

    @Override
    public boolean isValid(String newPassword, ConstraintValidatorContext context) {
        var username = request.getHeader(CredentialsArgumentResolver.USERNAME_HEADER);
        var enteredPassword = request.getHeader(CredentialsArgumentResolver.PASSWORD_HEADER);
        return userRepository.findByUsername(username)
                .map(UserEntity::getPassword)
                .filter(oldPassword -> oldPassword.equals(enteredPassword))
                .filter(oldPassword -> oldPassword.equals(newPassword))
                .isEmpty();
    }
}
