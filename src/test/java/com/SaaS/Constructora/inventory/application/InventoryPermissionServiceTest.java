package com.SaaS.Constructora.inventory.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.MembershipStatus;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.infrastructure.Project;
import com.SaaS.Constructora.projects.infrastructure.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

class InventoryPermissionServiceTest {

    private final MembershipRepository memberships = mock(MembershipRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final UUID tenantId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private InventoryPermissionService service;
    private Project project;

    @BeforeEach
    void setUp() {
        reset(memberships, projects);
        service = new InventoryPermissionService(memberships, projects);
        project = new Project(tenantId, "Proyecto", "Cliente", "Cali");
    }

    @Test
    void permitsEveryGrantedInventoryCapabilityForVisibleMember() {
        Membership member = new Membership(UUID.randomUUID(), userId, tenantId, Role.MEMBER,
                MembershipStatus.ACTIVE, true, false, false, false, false,
                true, true, true, true, true, true, LocalDateTime.now());
        when(memberships.findActiveByUserIdAndTenantId(userId, tenantId)).thenReturn(Optional.of(member));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.of(project));
        when(projects.findVisibleProjectIds(tenantId, userId, false)).thenReturn(List.of(projectId));

        assertSame(project, service.requireView(tenantId, projectId, userId));
        assertSame(project, service.requireViewCosts(tenantId, projectId, userId));
        assertSame(project, service.requireManagePurchases(tenantId, projectId, userId));
        assertSame(project, service.requireRegisterConsumption(tenantId, projectId, userId));
        assertSame(project, service.requireReversePurchases(tenantId, projectId, userId));
        assertSame(project, service.requireManageBudget(tenantId, projectId, userId));
    }

    @Test
    void missingMembershipIsForbidden() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.requireMembership(tenantId, userId));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void missingProjectIsNotFound() {
        Membership member = memberWithPermissions(true);
        when(memberships.findActiveByUserIdAndTenantId(userId, tenantId)).thenReturn(Optional.of(member));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.requireView(tenantId, projectId, userId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void missingCapabilityIsForbidden() {
        Membership member = memberWithPermissions(false);
        when(memberships.findActiveByUserIdAndTenantId(userId, tenantId)).thenReturn(Optional.of(member));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.of(project));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.requireManagePurchases(tenantId, projectId, userId));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void memberCannotAccessProjectOutsideTheirAssignments() {
        Membership member = memberWithPermissions(true);
        when(memberships.findActiveByUserIdAndTenantId(userId, tenantId)).thenReturn(Optional.of(member));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.of(project));
        when(projects.findVisibleProjectIds(tenantId, userId, false)).thenReturn(List.of());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.requireView(tenantId, projectId, userId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    private Membership memberWithPermissions(boolean allowed) {
        return new Membership(UUID.randomUUID(), userId, tenantId, Role.MEMBER, MembershipStatus.ACTIVE,
                true, false, false, false, false, allowed, allowed, allowed, allowed, allowed, allowed,
                LocalDateTime.now());
    }
}