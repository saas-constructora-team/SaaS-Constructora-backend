package com.SaaS.Constructora.shared.security;

import com.SaaS.Constructora.shared.api.ApiError;
import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import tools.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

/**
 * Valida que el usuario autenticado tenga una membresía activa en el tenant
 * indicado por su JWT y publica ese tenant en {@link TenantContext}.
 * <p>
 * Se ejecuta dentro de la cadena de seguridad, después de que el resource
 * server haya validado el token y poblado el {@code SecurityContext}. De este
 * modo una petición sin membresía se rechaza con 403 antes de llegar a
 * cualquier controlador.
 */
public class MembershipValidationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(MembershipValidationFilter.class);

    private final MembershipRepository membershipRepository;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;

    public MembershipValidationFilter(MembershipRepository membershipRepository,
                                      EntityManager entityManager, ObjectMapper objectMapper) {
        this.membershipRepository = membershipRepository;
        this.entityManager = entityManager;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        AuthenticatedUser user;
        try {
            user = currentUser();
        } catch (ResponseStatusException ex) {
            // La excepción se lanza dentro de un filtro, fuera del DispatcherServlet:
            // hay que trasladarla a la respuesta HTTP para no terminar en un 500.
            writeError(response, ex);
            return;
        }
        if (user == null) {
            // Endpoint público o sin token: la autorización HTTP decide si pasa.
            filterChain.doFilter(request, response);
            return;
        }

        Membership membership;
        try {
            // La membresía se busca por el tenant del JWT: el contexto autenticado
            // no puede operar sobre una empresa distinta de la que el token declara,
            // aunque el usuario pertenezca a varias.
            membership = membershipRepository
                    .findActiveByUserIdAndTenantId(user.userId(), user.tenantId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Usuario no tiene membresía activa en esta empresa"));
        } catch (ResponseStatusException ex) {
            writeError(response, ex);
            return;
        } catch (DataAccessException ex) {
            // Este filtro está fuera del DispatcherServlet: el @RestControllerAdvice
            // no puede sanitizar aquí, así que se escribe la respuesta directamente.
            log.error("No se pudo validar la membresía del usuario", ex);
            writeError(response, ApiError.serviceUnavailable());
            return;
        }

        TenantScope tenantScope = new TenantScope(entityManager);
        try {
            tenantScope.bind(membership.getTenantId(), membership.getRole());
            filterChain.doFilter(request, response);
        } finally {
            tenantScope.clear();
        }
    }

    private void writeError(HttpServletResponse response, ResponseStatusException exception)
            throws IOException {
        int status = exception.getStatusCode().value();
        HttpStatus httpStatus = HttpStatus.valueOf(status);
        writeError(response, ApiError.of(status, httpStatus.getReasonPhrase(), exception.getReason()));
    }

    private void writeError(HttpServletResponse response, ApiError error) throws IOException {
        response.setStatus(error.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), error);
    }

    /** Extrae el contexto del JWT que el resource server dejó en el SecurityContext. */
    private static AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        return AuthenticatedUser.from(jwt);
    }
}
