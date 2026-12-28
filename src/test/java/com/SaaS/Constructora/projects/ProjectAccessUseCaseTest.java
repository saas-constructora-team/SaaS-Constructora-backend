package com.SaaS.Constructora.projects;

import com.SaaS.Constructora.identity.application.ListUserTenantsUseCase;
import com.SaaS.Constructora.identity.application.UserTenant;
import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.MembershipStatus;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.application.ProjectAccessUseCase;
import com.SaaS.Constructora.projects.application.ProjectService;
import com.SaaS.Constructora.projects.interfaces.AccessResponse;
import com.SaaS.Constructora.projects.interfaces.ProjectResponse;
import com.SaaS.Constructora.shared.security.TenantScope;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProjectAccessUseCaseTest {

    private final ListUserTenantsUseCase listUserTenants = mock(ListUserTenantsUseCase.class);
    private final MembershipRepository membershipRepository = mock(MembershipRepository.class);
    private final ProjectService projectService = mock(ProjectService.class);
    private final TenantScope tenantScope = mock(TenantScope.class);
    private final ProjectAccessUseCase useCase = new ProjectAccessUseCase(
            listUserTenants, membershipRepository, projectService, tenantScope);

    private final UUID userId = UUID.randomUUID();

    @Test
    void reuneEmpresasCapacidadesYProyectosDeTodasLasMembresiasActivas() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID projectA = UUID.randomUUID();
        UUID projectB = UUID.randomUUID();
        when(listUserTenants.list(userId)).thenReturn(List.of(
                new UserTenant(tenantA, "Constructora A", "a", "ADMIN"),
                new UserTenant(tenantB, "Constructora B", "b", "MEMBER")));
        when(membershipRepository.findActiveByUserIdAndTenantId(userId, tenantA))
                .thenReturn(Optional.of(membership(tenantA, Role.ADMIN, false)));
        when(membershipRepository.findActiveByUserIdAndTenantId(userId, tenantB))
                .thenReturn(Optional.of(membership(tenantB, Role.MEMBER, true)));
        when(tenantScope.runAs(eq(tenantA), eq(Role.ADMIN), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get());
        when(tenantScope.runAs(eq(tenantB), eq(Role.MEMBER), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get());
        when(projectService.list(eq(tenantA), eq(userId), eq(Role.ADMIN)))
                .thenReturn(List.of(project(projectA, tenantA)));
        when(projectService.list(eq(tenantB), eq(userId), eq(Role.MEMBER)))
                .thenReturn(List.of(project(projectB, tenantB)));

        AccessResponse access = useCase.get(userId);

        assertEquals(2, access.tenants().size());
        assertEquals(2, access.projects().size());
        assertEquals(tenantA, access.projects().get(0).tenantId());
        assertEquals(projectA, access.projects().get(0).id());
        assertEquals(tenantB, access.projects().get(1).tenantId());
        assertEquals(projectB, access.projects().get(1).id());

        AccessResponse.Capabilities admin = access.tenants().get(0).capabilities();
        assertTrue(admin.administerUsers());
        assertTrue(admin.viewInventory());
        assertTrue(admin.createTasks());
        AccessResponse.Capabilities member = access.tenants().get(1).capabilities();
        assertFalse(member.administerUsers());
        assertTrue(member.viewInventory());
        assertFalse(member.createTasks());
    }

    private Membership membership(UUID tenantId, Role role, boolean inventoryViewAllowed) {
        return new Membership(UUID.randomUUID(), userId, tenantId, role, MembershipStatus.ACTIVE,
                true, false, false, false, false,
                inventoryViewAllowed, false, false, false, false, false, LocalDateTime.now());
    }

    private ProjectResponse project(UUID projectId, UUID tenantId) {
        return new ProjectResponse(projectId, tenantId, "Obra", null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null,
                null, false, false, false, false, null, LocalDateTime.now(), null);
    }
}
