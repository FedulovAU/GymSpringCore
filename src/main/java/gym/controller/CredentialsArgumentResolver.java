package gym.controller;

import gym.dto.request.Credentials;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

public class CredentialsArgumentResolver implements HandlerMethodArgumentResolver {
    public static final String USERNAME_HEADER = "X-Username";
    public static final String PASSWORD_HEADER = "X-Password";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(Credentials.class);
    }

    @Override
    public Credentials resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        return new Credentials(webRequest.getHeader(USERNAME_HEADER), webRequest.getHeader(PASSWORD_HEADER));
    }
}
