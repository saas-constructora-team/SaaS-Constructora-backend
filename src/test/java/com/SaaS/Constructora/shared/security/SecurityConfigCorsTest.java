package com.SaaS.Constructora.shared.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica la configuración de CORS que se registra en la cadena de seguridad.
 * Es una prueba unitaria: no necesita base de datos ni contenedores.
 */
class SecurityConfigCorsTest {

    private final SecurityConfig securityConfig = new SecurityConfig(null, null);

    @Test
    void permiteSoloLosOrigenesConfiguradosMetodosYHeadersNecesarios() {
        CorsConfigurationSource source = securityConfig.corsConfigurationSource(
                " https://frontend.example.com , http://localhost:4200 , ");

        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest());

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedOrigins())
                .containsExactly("https://frontend.example.com", "http://localhost:4200");
        assertThat(cors.getAllowedMethods())
                .containsExactly("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
        assertThat(cors.getAllowedHeaders())
                .containsExactly("Authorization", "Content-Type", "Accept");
        // La autenticación es Bearer JWT, no cookies: no se necesitan credenciales.
        assertThat(cors.getAllowCredentials()).isFalse();
        assertThat(cors.getMaxAge()).isEqualTo(86400L);
    }

    @Test
    void porDefectoSoloSePermiteElOrigenDeDesarrollo() {
        CorsConfigurationSource source = securityConfig.corsConfigurationSource("http://localhost:4200");

        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest());

        assertThat(cors.getAllowedOrigins()).containsExactly("http://localhost:4200");
    }
}
