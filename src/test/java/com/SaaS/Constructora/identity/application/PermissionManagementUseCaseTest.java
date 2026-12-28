package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prueba las guardas de concesión del permiso de creación de proyectos:
 * un ADMIN no puede concedérselo a sí mismo ni a otro ADMIN.
 */
class PermissionManagementUseCaseTest {

    private final MembershipRepository memberships = mock(MembershipRepository.class);
    private final UserQueryService userQueryService = mock(UserQueryService.class);
    private final PermissionManagementUseCase useCase =
            new PermissionManagementUseCase(memberships, userQueryService);

    @Test
    void unAdminNoPuedeConcederseElPermisoASiMismo() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> useCase.enableCrossTenantProjectCreation(tenantId, actor, actor));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(userQueryService, never()).ensureBelongsToTenant(any(), any());
        verify(memberships, never()).save(any());
    }

    @Test
    void unAdminNoPuedeConcederElPermisoAOtroAdmin() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        when(userQueryService.ensureBelongsToTenant(targetUserId, tenantId))
                .thenReturn(new UserSummary(targetUserId, "admin@prueba.com", "Admin",
                        Role.ADMIN, true));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> useCase.enableCrossTenantProjectCreation(tenantId, actor, targetUserId));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(memberships, never()).save(any());
    }

    @Test
    void unAdminPuedeConcederElPermisoAUnMember() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        Membership membership = baseMembership(targetUserId, tenantId, Role.MEMBER);
        when(userQueryService.ensureBelongsToTenant(targetUserId, tenantId))
                .thenReturn(new UserSummary(targetUserId, "miembro@prueba.com", "Miembro",
                        Role.MEMBER, true));
        when(memberships.findActiveByUserIdAndTenantId(targetUserId, tenantId))
                .thenReturn(Optional.of(membership));

        UserSummary result = useCase.enableCrossTenantProjectCreation(tenantId, actor, targetUserId);

        assertTrue(result.canCreateProjects());
        verify(memberships).save(any(Membership.class));
    }

    @Test
    void revocarElPermisoDeUnMemberActualizaLaMembresia() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        Membership membership = baseMembership(targetUserId, tenantId, Role.MEMBER)
                .withCrossTenantProjectCreationPermission(true);
        when(userQueryService.ensureBelongsToTenant(targetUserId, tenantId))
                .thenReturn(new UserSummary(targetUserId, "miembro@prueba.com", "Miembro",
                        Role.MEMBER, true));
        when(memberships.findActiveByUserIdAndTenantId(targetUserId, tenantId))
                .thenReturn(Optional.of(membership));

        UserSummary result = useCase.disableCrossTenantProjectCreation(tenantId, actor, targetUserId);

        assertEquals(false, result.canCreateProjects());
        verify(memberships).save(any(Membership.class));
    }

    @Test
    void concesionIdempotenteNoPersisteSiYaTieneElPermiso() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        Membership membership = baseMembership(targetUserId, tenantId, Role.MEMBER)
                .withCrossTenantProjectCreationPermission(true);
        when(userQueryService.ensureBelongsToTenant(targetUserId, tenantId))
                .thenReturn(new UserSummary(targetUserId, "miembro@prueba.com", "Miembro",
                        Role.MEMBER, true));
        when(memberships.findActiveByUserIdAndTenantId(targetUserId, tenantId))
                .thenReturn(Optional.of(membership));

        useCase.enableCrossTenantProjectCreation(tenantId, actor, targetUserId);

        verify(memberships, never()).save(any());
    }

    @Test
    void conUnTargetInexistenteEs404() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        when(userQueryService.ensureBelongsToTenant(targetUserId, tenantId))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> useCase.enableCrossTenantProjectCreation(tenantId, actor, targetUserId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(memberships, never()).save(any());
    }

    private static Membership baseMembership(UUID userId, UUID tenantId, Role role) {
        return new Membership(UUID.randomUUID(), userId, tenantId, role, true,
                LocalDateTime.now());
    }
}
