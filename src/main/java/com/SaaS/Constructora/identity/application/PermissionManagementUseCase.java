package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/**
 * Caso de uso de administración de permisos dentro de una empresa.
 * Un ADMIN habilita o deshabilita los permisos de un usuario cambiando su rol
 * entre ADMIN y MEMBER, o concediendo el permiso puntual de creación de
 * personal a un MEMBER. El tenant siempre proviene del token del solicitante.
 */
@Service
public class PermissionManagementUseCase {

    private final MembershipRepository membershipRepository;
    private final UserQueryService userQueryService;

    public PermissionManagementUseCase(MembershipRepository membershipRepository,
                                       UserQueryService userQueryService) {
        this.membershipRepository = membershipRepository;
        this.userQueryService = userQueryService;
    }

    /** Habilita los permisos de administración del usuario indicado. */
    @Transactional
    public UserSummary enable(UUID tenantId, UUID userId) {
        return changeRole(tenantId, userId, Role.ADMIN);
    }

    /** Deshabilita los permisos de administración del usuario indicado. */
    @Transactional
    public UserSummary disable(UUID tenantId, UUID userId) {
        return changeRole(tenantId, userId, Role.MEMBER);
    }

    /** Habilita a un MEMBER para crear personal de la empresa. */
    @Transactional
    public UserSummary enablePersonnelCreation(UUID tenantId, UUID userId) {
        return changePersonnelCreation(tenantId, userId, true);
    }

    /** Revoca el permiso de creación de personal de un MEMBER. */
    @Transactional
    public UserSummary disablePersonnelCreation(UUID tenantId, UUID userId) {
        return changePersonnelCreation(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para consultar candidatos a asignación de proyectos. */
    @Transactional
    public UserSummary enableAssignmentCandidatesView(UUID tenantId, UUID userId) {
        return changeAssignmentCandidatesView(tenantId, userId, true);
    }

    /** Revoca el permiso de consultar candidatos a asignación de un MEMBER. */
    @Transactional
    public UserSummary disableAssignmentCandidatesView(UUID tenantId, UUID userId) {
        return changeAssignmentCandidatesView(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para crear tareas en los proyectos asignados. */
    @Transactional
    public UserSummary enableTaskCreation(UUID tenantId, UUID userId) {
        return changeTaskCreation(tenantId, userId, true);
    }

    /** Revoca el permiso de creación de tareas del usuario indicado. */
    @Transactional
    public UserSummary disableTaskCreation(UUID tenantId, UUID userId) {
        return changeTaskCreation(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para editar/eliminar entradas de la bitácora. */
    @Transactional
    public UserSummary enableSiteLogManagement(UUID tenantId, UUID userId) {
        return changeSiteLogManagement(tenantId, userId, true);
    }

    /** Revoca el permiso de gestionar la bitácora del usuario indicado. */
    @Transactional
    public UserSummary disableSiteLogManagement(UUID tenantId, UUID userId) {
        return changeSiteLogManagement(tenantId, userId, false);
    }

    /**
     * Habilita o revoca el permiso puntual para crear proyectos en la empresa
     * de la membresía. Solo lo concede un ADMIN a un MEMBER distinto de sí mismo.
     */
    @Transactional
    public UserSummary enableCrossTenantProjectCreation(UUID tenantId, UUID actorUserId, UUID userId) {
        return changeCrossTenantProjectCreation(tenantId, actorUserId, userId, true);
    }

    @Transactional
    public UserSummary disableCrossTenantProjectCreation(UUID tenantId, UUID actorUserId, UUID userId) {
        return changeCrossTenantProjectCreation(tenantId, actorUserId, userId, false);
    }

    private UserSummary changeCrossTenantProjectCreation(UUID tenantId, UUID actorUserId,
                                                         UUID userId, boolean allowed) {
        if (actorUserId != null && actorUserId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puede concederse permisos a sí mismo");
        }
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        if (target.role().isAdmin()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El rol de administrador ya habilita la creación de proyectos en su empresa");
        }
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isCrossTenantProjectCreationAllowed() != allowed) {
            membership = membership.withCrossTenantProjectCreationPermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeRole(UUID tenantId, UUID userId, Role targetRole) {
        // Valida que el usuario exista y pertenezca al tenant del solicitante.
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);

        Membership membership = requireMembership(tenantId, userId);

        // La operación es idempotente: si ya tiene el rol pedido no se persiste nada.
        if (membership.getRole() != targetRole) {
            membership = membership.withRole(targetRole);
            membershipRepository.save(membership);
        }

        return summaryOf(target, membership);
    }

    private UserSummary changePersonnelCreation(UUID tenantId, UUID userId, boolean allowed) {
        // Valida que el usuario exista y pertenezca al tenant del solicitante.
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);

        Membership membership = requireMembership(tenantId, userId);

        // La operación es idempotente: si el permiso ya tiene el valor pedido no se persiste nada.
        if (membership.isPersonnelCreationAllowed() != allowed) {
            membership = membership.withPersonnelCreationPermission(allowed);
            membershipRepository.save(membership);
        }

        return summaryOf(target, membership);
    }

    private UserSummary changeAssignmentCandidatesView(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);

        if (membership.isAssignmentCandidatesViewAllowed() != allowed) {
            membership = membership.withAssignmentCandidatesViewPermission(allowed);
            membershipRepository.save(membership);
        }

        return summaryOf(target, membership);
    }

    private UserSummary changeTaskCreation(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);

        if (membership.isTaskCreationAllowed() != allowed) {
            membership = membership.withTaskCreationPermission(allowed);
            membershipRepository.save(membership);
        }

        return summaryOf(target, membership);
    }

    /** Habilita a un MEMBER para gestionar el presupuesto del proyecto. */
    @Transactional
    public UserSummary enableProjectBudgetManagement(UUID tenantId, UUID userId) {
        return changeProjectBudgetManagement(tenantId, userId, true);
    }

    /** Revoca el permiso de gestionar presupuesto del usuario indicado. */
    @Transactional
    public UserSummary disableProjectBudgetManagement(UUID tenantId, UUID userId) {
        return changeProjectBudgetManagement(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para ver inventario. */
    @Transactional
    public UserSummary enableInventoryView(UUID tenantId, UUID userId) {
        return changeInventoryView(tenantId, userId, true);
    }

    /** Revoca el permiso de ver inventario del usuario indicado. */
    @Transactional
    public UserSummary disableInventoryView(UUID tenantId, UUID userId) {
        return changeInventoryView(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para ver costos de inventario/presupuesto. */
    @Transactional
    public UserSummary enableInventoryCostsView(UUID tenantId, UUID userId) {
        return changeInventoryCostsView(tenantId, userId, true);
    }

    /** Revoca el permiso de ver costos de inventario del usuario indicado. */
    @Transactional
    public UserSummary disableInventoryCostsView(UUID tenantId, UUID userId) {
        return changeInventoryCostsView(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para gestionar compras de inventario. */
    @Transactional
    public UserSummary enableInventoryPurchasesManage(UUID tenantId, UUID userId) {
        return changeInventoryPurchasesManage(tenantId, userId, true);
    }

    /** Revoca el permiso de gestionar compras de inventario del usuario indicado. */
    @Transactional
    public UserSummary disableInventoryPurchasesManage(UUID tenantId, UUID userId) {
        return changeInventoryPurchasesManage(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para registrar consumos de inventario. */
    @Transactional
    public UserSummary enableInventoryConsumptionRegister(UUID tenantId, UUID userId) {
        return changeInventoryConsumptionRegister(tenantId, userId, true);
    }

    /** Revoca el permiso de registrar consumos del usuario indicado. */
    @Transactional
    public UserSummary disableInventoryConsumptionRegister(UUID tenantId, UUID userId) {
        return changeInventoryConsumptionRegister(tenantId, userId, false);
    }

    /** Habilita a un MEMBER para reversar compras de inventario. */
    @Transactional
    public UserSummary enableInventoryPurchasesReverse(UUID tenantId, UUID userId) {
        return changeInventoryPurchasesReverse(tenantId, userId, true);
    }

    /** Revoca el permiso de reversar compras del usuario indicado. */
    @Transactional
    public UserSummary disableInventoryPurchasesReverse(UUID tenantId, UUID userId) {
        return changeInventoryPurchasesReverse(tenantId, userId, false);
    }

    private UserSummary changeProjectBudgetManagement(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isProjectBudgetManageAllowed() != allowed) {
            membership = membership.withProjectBudgetManagePermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeInventoryView(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isInventoryViewAllowed() != allowed) {
            membership = membership.withInventoryViewPermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeInventoryCostsView(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isInventoryCostsViewAllowed() != allowed) {
            membership = membership.withInventoryCostsViewPermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeInventoryPurchasesManage(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isInventoryPurchasesManageAllowed() != allowed) {
            membership = membership.withInventoryPurchasesManagePermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeInventoryConsumptionRegister(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isInventoryConsumptionRegisterAllowed() != allowed) {
            membership = membership.withInventoryConsumptionRegisterPermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeInventoryPurchasesReverse(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);
        if (membership.isInventoryPurchasesReverseAllowed() != allowed) {
            membership = membership.withInventoryPurchasesReversePermission(allowed);
            membershipRepository.save(membership);
        }
        return summaryOf(target, membership);
    }

    private UserSummary changeSiteLogManagement(UUID tenantId, UUID userId, boolean allowed) {
        UserSummary target = userQueryService.ensureBelongsToTenant(userId, tenantId);
        Membership membership = requireMembership(tenantId, userId);

        if (membership.isSiteLogManagementAllowed() != allowed) {
            membership = membership.withSiteLogManagementPermission(allowed);
            membershipRepository.save(membership);
        }

        return summaryOf(target, membership);
    }

    private Membership requireMembership(UUID tenantId, UUID userId) {
        return membershipRepository.findActiveByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private static UserSummary summaryOf(UserSummary target, Membership membership) {
        return new UserSummary(target.id(), target.email(), target.fullName(), target.username(),
                membership.getRole(), target.active(), membership.canCreatePersonnel(),
                membership.canViewAssignmentCandidates(), membership.canCreateTasks(),
                membership.canManageSiteLog(), membership.canViewInventory(), membership.canViewInventoryCosts(),
                membership.canManageInventoryPurchases(), membership.canRegisterInventoryConsumption(),
                membership.canReverseInventoryPurchases(), membership.canManageProjectBudget(),
                membership.isCrossTenantProjectCreationAllowed());
    }
}
