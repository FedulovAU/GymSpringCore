package gym.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SecurityConfigTest {

    private static final String ALLOWED_ORIGIN = "http://localhost:3000";
    private static final String OTHER_ORIGIN = "http://localhost:4000";
    private static final List<String> ALLOWED_METHODS = List.of("GET", "POST");
    private static final List<String> ALLOWED_HEADERS = List.of("Authorization");

    private CorsConfiguration configuration;

    @BeforeEach
    void setUp() {
        var properties = new CorsConfigurationProperties(List.of(ALLOWED_ORIGIN), ALLOWED_METHODS, ALLOWED_HEADERS);
        var request = new MockHttpServletRequest("GET", "/trainees");
        configuration = new SecurityConfig().corsConfigurationSource(properties).getCorsConfiguration(request);
    }

    @Test
    void corsConfigurationSource_allowedOrigin_allowsConfiguredMethodsAndHeaders() {
        assertEquals(ALLOWED_ORIGIN, configuration.checkOrigin(ALLOWED_ORIGIN));
        assertEquals(ALLOWED_METHODS, configuration.getAllowedMethods());
        assertEquals(ALLOWED_HEADERS, configuration.getAllowedHeaders());
    }

    @Test
    void corsConfigurationSource_otherOrigin_isRejected() {
        assertNull(configuration.checkOrigin(OTHER_ORIGIN));
    }
}
