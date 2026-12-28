package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.application.ports.TenantRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.identity.domain.Tenant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Puerta de entrada pública del módulo identity para resolver el tenant en el
 * que un usuario puede crear un proyecto.
 * <p>
 * Sin un destino solicitado, solo se permite el tenant del que el usuario es
 * dueño ({@link Tenant#isOwnedBy(UUID)}) y tiene membresía activa de ADMIN.
 * Con un destino explícito, se exige membresía activa en ese tenant y el
 * permiso puntual concedido en esa misma membresía. El JWT y las cabeceras del
 * cliente nunca determinan el destino.
 */
@Service
public class ProjectCreationTenantResolver {

    /** Tenant destino autorizado y rol efectivo del usuario en ese tenant. */
    public record ProjectCreationTarget(UUID tenantId, Role role) { }

    private final MembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;

    public ProjectCreationTenantResolver(MembershipRepository membershipRepository,
                                         TenantRepository tenantRepository) {
        this.membershipRepository = membershipRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public ProjectCreationTarget resolve(UUID userId, UUID requestedTargetTenantId) {
        if (requestedTargetTenantId != null) {
            Membership membership = membershipRepository
                    .findActiveByUserIdAndTenantId(userId, requestedTargetTenantId)
                    .orElse(null);
            Tenant tenant = tenantRepository.findById(requestedTargetTenantId).orElse(null);
            if (membership == null || !membership.isAccessible() || tenant == null
                    || !membership.canCreateProjectIn(requestedTargetTenantId)) {
                // Respuesta genérica: no revela si el tenant existe o si el usuario pertenece.
                throw forbidden();
            }
            return new ProjectCreationTarget(requestedTargetTenantId, membership.getRole());
        }

        List<Membership> activeMemberships = membershipRepository.findActiveByUserId(userId);
        List<UUID> adminTenantIds = activeMemberships.stream()
                .filter(m -> m.isAccessible() && m.getRole().isAdmin())
                .map(Membership::getTenantId)
                .toList();
        if (adminTenantIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tiene una empresa propia para crear proyectos");
        }

        Set<UUID> ownedTenantIds = tenantRepository.findAllById(adminTenantIds).stream()
                .filter(t -> t.isOwnedBy(userId))
                .map(Tenant::getId)
                .collect(Collectors.toSet());

        List<ProjectCreationTarget> candidates = activeMemberships.stream()
                .filter(m -> m.getRole().isAdmin() && ownedTenantIds.contains(m.getTenantId()))
                .map(m -> new ProjectCreationTarget(m.getTenantId(), m.getRole()))
                .toList();

        if (candidates.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tiene una empresa propia para crear proyectos");
        }
        if (candidates.size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seleccione la empresa destino del proyecto");
        }
        return candidates.get(0);
    }

    private static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN,
                "No tiene permisos para crear proyectos en esta empresa");
    }
}
