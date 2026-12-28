package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipInvitationRepository;
import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.shared.events.MembershipRevoked;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Caso de uso: un ADMIN revoca la membresía de un usuario en su empresa.
 * <p>
 * Deshabilita el acceso al tenant e invalida las invitaciones pendientes; el
 * evento {@link MembershipRevoked} retira AFTER_COMMIT todas las asignaciones
 * del usuario desde el módulo de proyectos. Para retirarlo de un solo proyecto
 * se usa la desasignación de asignaciones de ese proyecto.
 */
@Service
public class RevokeMembershipUseCase {

    private final MembershipRepository membershipRepository;
    private final MembershipInvitationRepository invitationRepository;
    private final UserQueryService userQueryService;
    private final ApplicationEventPublisher events;

    public RevokeMembershipUseCase(MembershipRepository membershipRepository,
                                   MembershipInvitationRepository invitationRepository,
                                   UserQueryService userQueryService,
                                   ApplicationEventPublisher events) {
        this.membershipRepository = membershipRepository;
        this.invitationRepository = invitationRepository;
        this.userQueryService = userQueryService;
        this.events = events;
    }

    @Transactional
    public void revoke(UUID tenantId, UUID userId, UUID actorUserId) {
        // La autoridad se resuelve contra la membresía activa en BD, no contra el
        // claim del JWT, que puede quedar obsoleto.
        UserSummary actor = userQueryService.ensureBelongsToTenant(actorUserId, tenantId);
        if (!actor.canManageAssignments()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un administrador puede revocar la membresía de un usuario");
        }
        if (userId.equals(actorUserId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No puede revocar su propia membresía");
        }

        Membership membership = membershipRepository
                .findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        // Idempotente: una membresía ya deshabilitada no vuelve a publicar el evento.
        if (!membership.isActive()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        membershipRepository.save(membership.revoked());
        invitationRepository.invalidateActiveForMembership(membership.getId());
        events.publishEvent(new MembershipRevoked(
                UUID.randomUUID(), tenantId, membership.getId(), userId, actorUserId, now));
    }
}
