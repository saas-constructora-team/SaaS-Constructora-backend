package com.SaaS.Constructora.inventory.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.infrastructure.Project;
import com.SaaS.Constructora.projects.infrastructure.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class InventoryPermissionService {

    private final MembershipRepository membershipRepository;
    private final ProjectRepository projectRepository;

    public InventoryPermissionService(MembershipRepository membershipRepository, ProjectRepository projectRepository) {
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public Project requireView(UUID tenantId, UUID projectId, UUID userId) {
        return require(tenantId, projectId, userId, Membership::canViewInventory, "ver inventario");
    }

    @Transactional(readOnly = true)
    public Project requireViewCosts(UUID tenantId, UUID projectId, UUID userId) {
        return require(tenantId, projectId, userId, Membership::canViewInventoryCosts, "ver costos de inventario");
    }

    @Transactional(readOnly = true)
    public Project requireManagePurchases(UUID tenantId, UUID projectId, UUID userId) {
        return require(tenantId, projectId, userId, Membership::canManageInventoryPurchases, "registrar compras de inventario");
    }

    @Transactional(readOnly = true)
    public Project requireRegisterConsumption(UUID tenantId, UUID projectId, UUID userId) {
        return require(tenantId, projectId, userId, Membership::canRegisterInventoryConsumption, "registrar consumos de inventario");
    }

    @Transactional(readOnly = true)
    public Project requireReversePurchases(UUID tenantId, UUID projectId, UUID userId) {
        return require(tenantId, projectId, userId, Membership::canReverseInventoryPurchases, "reversar compras de inventario");
    }

    @Transactional(readOnly = true)
    public Project requireManageBudget(UUID tenantId, UUID projectId, UUID userId) {
        return require(tenantId, projectId, userId, Membership::canManageProjectBudget, "gestionar el presupuesto del proyecto");
    }

    @Transactional(readOnly = true)
    public Membership requireMembership(UUID tenantId, UUID userId) {
        return membershipRepository.findActiveByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No tiene acceso a esta empresa"));
    }

    private Project require(UUID tenantId, UUID projectId, UUID userId, java.util.function.Predicate<Membership> capability, String action) {
        Membership membership = requireMembership(tenantId, userId);
        Project project = projectRepository.findByIdAndTenantId(projectId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        if (!capability.test(membership)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tiene permisos para " + action);
        }
        if (membership.getRole() != Role.ADMIN && !projectRepository.findVisibleProjectIds(tenantId, userId, false).contains(projectId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado");
        }
        return project;
    }
}
