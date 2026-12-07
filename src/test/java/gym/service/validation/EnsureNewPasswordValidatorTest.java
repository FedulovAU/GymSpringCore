package gym.service.validation;

import gym.controller.CredentialsArgumentResolver;
import gym.data.UserEntity;
import gym.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnsureNewPasswordValidatorTest {

    private static final String USERNAME = "John_Smith";
    private static final String OLD_PASSWORD = "oldPassword1";

    @Mock
    private UserRepository userRepository;
    @Mock
    private HttpServletRequest request;
    @Mock
    private ConstraintValidatorContext context;

    private EnsureNewPasswordValidator validator;

    @BeforeEach
    void setUp() {
        validator = new EnsureNewPasswordValidator(userRepository, request);
    }

    private static UserEntity user() {
        var user = new UserEntity();
        user.setUsername(USERNAME);
        user.setPassword(OLD_PASSWORD);
        return user;
    }

    @Test
    void isValid_differentPassword_returnsTrue() {
        when(request.getHeader(CredentialsArgumentResolver.USERNAME_HEADER)).thenReturn(USERNAME);
        when(request.getHeader(CredentialsArgumentResolver.PASSWORD_HEADER)).thenReturn(OLD_PASSWORD);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user()));

        assertTrue(validator.isValid("newPassword1", context));
        verify(request).getHeader(CredentialsArgumentResolver.USERNAME_HEADER);
        verify(request).getHeader(CredentialsArgumentResolver.PASSWORD_HEADER);
        verify(userRepository).findByUsername(USERNAME);
    }

    @Test
    void isValid_samePassword_returnsFalse() {
        when(request.getHeader(CredentialsArgumentResolver.USERNAME_HEADER)).thenReturn(USERNAME);
        when(request.getHeader(CredentialsArgumentResolver.PASSWORD_HEADER)).thenReturn(OLD_PASSWORD);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user()));

        assertFalse(validator.isValid(OLD_PASSWORD, context));
        verify(request).getHeader(CredentialsArgumentResolver.USERNAME_HEADER);
        verify(request).getHeader(CredentialsArgumentResolver.PASSWORD_HEADER);
        verify(userRepository).findByUsername(USERNAME);
    }

    @Test
    void isValid_samePasswordButWrongCredentials_returnsTrue() {
        when(request.getHeader(CredentialsArgumentResolver.USERNAME_HEADER)).thenReturn(USERNAME);
        when(request.getHeader(CredentialsArgumentResolver.PASSWORD_HEADER)).thenReturn("wrongPassword");
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user()));

        assertTrue(validator.isValid(OLD_PASSWORD, context));
        verify(request).getHeader(CredentialsArgumentResolver.USERNAME_HEADER);
        verify(request).getHeader(CredentialsArgumentResolver.PASSWORD_HEADER);
        verify(userRepository).findByUsername(USERNAME);
    }
}
