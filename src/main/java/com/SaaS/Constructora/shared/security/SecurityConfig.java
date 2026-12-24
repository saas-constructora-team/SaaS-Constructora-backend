package com.SaaS.Constructora.shared.security;

import com.SaaS.Constructora.shared.api.ApiError;
import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import tools.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Seguridad HTTP del monolito modular.
 * La autenticación se hace con JWT (Bearer) y el tenant se deriva de su claim
 * {@code tenant_id}; no se acepta un tenant enviado por el cliente.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final MembershipRepository membershipRepository;
    private final EntityManager entityManager;

    SecurityConfig(MembershipRepository membershipRepository, EntityManager entityManager) {
        this.membershipRepository = membershipRepository;
        this.entityManager = entityManager;
    }

    /**
     * CORS se configura en la cadena de seguridad (no solo en MVC) para que
     * TAMBIÉN las respuestas 401/403 generadas por Spring Security lleven las
     * cabeceras de acceso: si no, el navegador las reporta como error CORS y
     * el frontend no puede detectar una sesión expirada.
     *
     * <p>No se usa {@code allowCredentials}: la autenticación es Bearer JWT en
     * la cabecera {@code Authorization}, no cookies. Habilitarlo sin necesidad
     * ampliaría la superficie de ataque.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:4200}") String allowedOrigins) {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(false);
        // El header Authorization hace que cada petición sea "no simple" y
        // provoque un preflight; se cachea 24 h para no repetirlo.
        configuration.setMaxAge(86400L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
        http
            .cors(Customizer.withDefaults())
            // API stateless con autenticación Bearer JWT (sin cookies ni sesión).
            // CSRF protege flujos basados en cookies; no aplica aquí y se deshabilita intencionalmente.
            .csrf(csrf -> csrf.disable()) // codeql[java/spring-disabled-csrf-protection]
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/error", "/actuator/**",
                        "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    objectMapper.writeValue(response.getOutputStream(), ApiError.of(
                            HttpStatus.UNAUTHORIZED.value(), "Unauthorized",
                            "Se requiere autenticación", "UNAUTHORIZED"));
                })
                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType("application/json");
                    objectMapper.writeValue(response.getOutputStream(), ApiError.of(
                            HttpStatus.FORBIDDEN.value(), "Forbidden",
                            "No tiene permiso para esta operación", "FORBIDDEN"));
                }))
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
            // Debe ir después del resource server: allí ya está poblado el SecurityContext
            // con el JWT validado, del que se obtienen usuario y tenant.
            .addFilterAfter(
                new MembershipValidationFilter(membershipRepository, entityManager, objectMapper),
                BearerTokenAuthenticationFilter.class);
        return http.build();
    }
}
