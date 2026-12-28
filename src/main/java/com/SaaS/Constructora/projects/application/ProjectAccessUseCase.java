package com.SaaS.Constructora.projects.application;

import com.SaaS.Constructora.identity.application.ListUserTenantsUseCase;
import com.SaaS.Constructora.identity.application.UserTenant;
import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.interfaces.AccessResponse;
import com.SaaS.Constructora.shared.security.TenantScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Expone en una sola lectura las empresas activas, sus capacidades efectivas y
 * los proyectos visibles del usuario en todas ellas. Cada consulta de proyectos
 * se ejecuta bajo {@link TenantScope} con el tenant de la membresía, sin
 * consultar tablas de otros módulos directamente.
 */
@Service
public class ProjectAccessUseCase {

    private final ListUserTenantsUseCase listUserTenants;
    private final MembershipRepository membershipRepository;
    private final ProjectService projectService;
    private final TenantScope tenantScope;

    public ProjectAccessUseCase(ListUserTenantsUseCase listUserTenants,
                                MembershipRepository membershipRepository,
                                ProjectService projectService,
                                TenantScope tenantScope) {
        this.listUserTenants = listUserTenants;
        this.membershipRepository = membershipRepository;
        this.projectService = projectService;
        this.tenantScope = tenantScope;
    }

    @Transactional(readOnly = true)
    public AccessResponse get(UUID userId) {
        List<UserTenant> tenants = listUserTenants.list(userId);
        List<AccessResponse.TenantAccess> tenantAccesses = new ArrayList<>();
        List<AccessResponse.ProjectAccess> projectAccesses = new ArrayList<>();

        for (UserTenant tenant : tenants) {
            Membership membership = membershipRepository
                    .findActiveByUserIdAndTenantId(userId, tenant.tenantId())
                    .orElse(null);
            if (membership == null) {
                continue;
            }
            Role role = membership.getRole();
            tenantAccesses.add(new AccessResponse.TenantAccess(
                    tenant.tenantId(), tenant.name(), role.name(), capabilitiesOf(membership)));

            List<AccessResponse.ProjectAccess> visible = tenantScope.runAs(
                    tenant.tenantId(), role,
                    () -> projectService.list(tenant.tenantId(), userId, role).stream()
                            .map(project -> new AccessResponse.ProjectAccess(
                                    project.id(), project.tenantId(), project.name(), project.currentStageId()))
                            .toList());
            projectAccesses.addAll(visible);
        }
        return new AccessResponse(tenantAccesses, projectAccesses);
    }

    private AccessResponse.Capabilities capabilitiesOf(Membership membership) {
        UUID tenantId = membership.getTenantId();
        Role role = membership.getRole();
        boolean admin = role.isAdmin();
        return new AccessResponse.Capabilities(
                admin,
                admin,
                membership.canCreateProjectIn(tenantId),
                role.canDeleteProject(),
                membership.canCreatePersonnel(),
                membership.canManageSiteLog(),
                membership.canViewAssignmentCandidates(),
                membership.canCreateTasks(),
                membership.canViewInventory()
        );
    }
}
