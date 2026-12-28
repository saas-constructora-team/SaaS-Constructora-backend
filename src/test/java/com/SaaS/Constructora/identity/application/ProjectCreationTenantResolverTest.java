package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.application.ports.TenantRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.identity.domain.Tenant;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Prueba el resolvedor fail-closed que decide el tenant destino de la creación
 * de un proyecto: solo el tenant del que el usuario es dueño/ADMIN sin
 * selección, o el tenant seleccionado con membresía activa y permiso puntual.
 */
class ProjectCreationTenantResolverTest {

    private final MembershipRepository memberships = mock(MembershipRepository.class);
    private final TenantRepository tenants = mock(TenantRepository.class);
    private final ProjectCreationTenantResolver resolver =
            new ProjectCreationTenantResolver(memberships, tenants);

    @Test
    void sinSeleccionResuelveElUnicoTenantDelQueElUsuarioEsDuenoYAdmin() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        Membership membership = activeAdminMembership(userId, tenantId);
        Tenant tenant = ownedTenant(tenantId, userId);

        when(memberships.findActiveByUserId(userId)).thenReturn(List.of(membership));
        when(tenants.findAllById(anyCollection())).thenReturn(List.of(tenant));

        ProjectCreationTenantResolver.ProjectCreationTarget target =
                resolver.resolve(userId, null);

        assertEquals(tenantId, target.tenantId());
        assertEquals(Role.ADMIN, target.role());
    }

    @Test
    void sinSeleccionConDosTenantsPropiosPideSeleccionCon409() {
        UUID userId = UUID.randomUUID();
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        when(memberships.findActiveByUserId(userId)).thenReturn(List.of(
                activeAdminMembership(userId, tenantA),
                activeAdminMembership(userId, tenantB)));
        when(tenants.findAllById(anyCollection())).thenReturn(List.of(
                ownedTenant(tenantA, userId),
                ownedTenant(tenantB, userId)));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> resolver.resolve(userId, null));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void sinSeleccionConUnTenantAdminNoPropioEs403() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        when(memberships.findActiveByUserId(userId))
                .thenReturn(List.of(activeAdminMembership(userId, tenantId)));
        when(tenants.findAllById(anyCollection()))
                .thenReturn(List.of(ownedTenant(tenantId, UUID.randomUUID())));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> resolver.resolve(userId, null));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void sinSeleccionSinMembresiasAdminEs403() {
        UUID userId = UUID.randomUUID();
        when(memberships.findActiveByUserId(userId)).thenReturn(List.of());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> resolver.resolve(userId, null));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void conSeleccionExigeMembresiaActivaEnElTenantDestino() {
        UUID userId = UUID.randomUUID();
        UUID targetTenantId = UUID.randomUUID();
        when(memberships.findActiveByUserIdAndTenantId(userId, targetTenantId))
                .thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> resolver.resolve(userId, targetTenantId));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void conSeleccionYPermisoPuntualResuelveElTenantDestino() {
        UUID userId = UUID.randomUUID();
        UUID targetTenantId = UUID.randomUUID();
        Membership membership = baseMembership(userId, targetTenantId, Role.MEMBER)
                .withCrossTenantProjectCreationPermission(true);
        when(memberships.findActiveByUserIdAndTenantId(userId, targetTenantId))
                .thenReturn(Optional.of(membership));
        when(tenants.findById(targetTenantId))
                .thenReturn(Optional.of(ownedTenant(targetTenantId, UUID.randomUUID())));

        ProjectCreationTenantResolver.ProjectCreationTarget target =
                resolver.resolve(userId, targetTenantId);

        assertEquals(targetTenantId, target.tenantId());
        assertEquals(Role.MEMBER, target.role());
    }

    @Test
    void conSeleccionSinPermisoPuntualEs403() {
        UUID userId = UUID.randomUUID();
        UUID targetTenantId = UUID.randomUUID();
        Membership membership = baseMembership(userId, targetTenantId, Role.MEMBER);
        when(memberships.findActiveByUserIdAndTenantId(userId, targetTenantId))
                .thenReturn(Optional.of(membership));
        when(tenants.findById(targetTenantId))
                .thenReturn(Optional.of(ownedTenant(targetTenantId, UUID.randomUUID())));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> resolver.resolve(userId, targetTenantId));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void conSeleccionAdminResuelveSinPermisoPuntual() {
        UUID userId = UUID.randomUUID();
        UUID targetTenantId = UUID.randomUUID();
        Membership membership = activeAdminMembership(userId, targetTenantId);
        when(memberships.findActiveByUserIdAndTenantId(userId, targetTenantId))
                .thenReturn(Optional.of(membership));
        when(tenants.findById(targetTenantId))
                .thenReturn(Optional.of(ownedTenant(targetTenantId, UUID.randomUUID())));

        ProjectCreationTenantResolver.ProjectCreationTarget target =
                resolver.resolve(userId, targetTenantId);

        assertNotNull(target);
        assertEquals(targetTenantId, target.tenantId());
        assertEquals(Role.ADMIN, target.role());
    }

    private static Membership activeAdminMembership(UUID userId, UUID tenantId) {
        return new Membership(UUID.randomUUID(), userId, tenantId, Role.ADMIN, true,
                LocalDateTime.now());
    }

    private static Membership baseMembership(UUID userId, UUID tenantId, Role role) {
        return new Membership(UUID.randomUUID(), userId, tenantId, role, true,
                LocalDateTime.now());
    }

    private static Tenant ownedTenant(UUID tenantId, UUID ownerUserId) {
        return new Tenant(tenantId, "Constructora", "constructora", null, null, null, null, null,
                ownerUserId, LocalDateTime.now());
    }
}
