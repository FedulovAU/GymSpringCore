package gym.controller;

import gym.dto.request.Credentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.web.context.request.NativeWebRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CredentialsArgumentResolverTest {

    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD = "password1";

    @Mock
    private MethodParameter parameter;
    @Mock
    private NativeWebRequest webRequest;

    private CredentialsArgumentResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new CredentialsArgumentResolver();
    }

    @Test
    void supportsParameter_credentialsType_returnsTrue() {
        doReturn(Credentials.class).when(parameter).getParameterType();

        assertTrue(resolver.supportsParameter(parameter));
        verify(parameter).getParameterType();
    }

    @Test
    void supportsParameter_otherType_returnsFalse() {
        doReturn(String.class).when(parameter).getParameterType();

        assertFalse(resolver.supportsParameter(parameter));
        verify(parameter).getParameterType();
    }

    @Test
    void resolveArgument_headersPresent_returnsCredentialsFromHeaders() {
        when(webRequest.getHeader(CredentialsArgumentResolver.USERNAME_HEADER)).thenReturn(USERNAME);
        when(webRequest.getHeader(CredentialsArgumentResolver.PASSWORD_HEADER)).thenReturn(PASSWORD);

        var credentials = resolver.resolveArgument(parameter, null, webRequest, null);

        assertEquals(new Credentials(USERNAME, PASSWORD), credentials);
        verify(webRequest).getHeader(CredentialsArgumentResolver.USERNAME_HEADER);
        verify(webRequest).getHeader(CredentialsArgumentResolver.PASSWORD_HEADER);
    }
}
