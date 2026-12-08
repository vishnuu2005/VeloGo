package com.velogo;

import com.velogo.security.JwtAuthenticationFilter;
import com.velogo.security.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig(jwtAuthenticationFilter);
        ReflectionTestUtils.setField(securityConfig, "allowedOrigins", List.of("http://localhost:5173"));
    }

    @Test
    void passwordEncoderUsesBCryptAndMatchesHashes() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();
        String hash = encoder.encode("StrongPass!23");

        assertNotEquals("StrongPass!23", hash);
        assertTrue(encoder.matches("StrongPass!23", hash));
        assertFalse(encoder.matches("WrongPass", hash));
    }

    @Test
    void corsConfigurationRestrictsOriginsAndAllowsCredentials() {
        CorsConfigurationSource source = securityConfig.corsConfigurationSource();
        CorsConfiguration config = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/rides"));

        assertNotNull(config);
        assertEquals(List.of("http://localhost:5173"), config.getAllowedOrigins());
        assertTrue(Boolean.TRUE.equals(config.getAllowCredentials()));
        assertTrue(config.getAllowedMethods().containsAll(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")));
    }
}
