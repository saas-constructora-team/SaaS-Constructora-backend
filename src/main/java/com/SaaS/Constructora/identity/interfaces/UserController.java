package com.SaaS.Constructora.identity.interfaces;

import com.SaaS.Constructora.identity.application.PermissionManagementUseCase;
import com.SaaS.Constructora.identity.application.RevokeMembershipUseCase;
import com.SaaS.Constructora.identity.application.UserQueryService;
import com.SaaS.Constructora.identity.interfaces.dto.UserResponse;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Listado de usuarios del tenant autenticado. Los ADMIN siempre pueden
 * consultarlo; un MEMBER solo si un ADMIN le habilitó explícitamente el
 * permiso de consultar candidatos a asignación.
 */
@RestController
@RequestMapping("/api/users")
class UserController {

    private final UserQueryService userQueryService;
    private final PermissionManagementUseCase permissionManagementUseCase;
    private final RevokeMembershipUseCase revokeMembershipUseCase;

    UserController(UserQueryService userQueryService,
                   PermissionManagementUseCase permissionManagementUseCase,
                   RevokeMembershipUseCase revokeMembershipUseCase) {
        this.userQueryService = userQueryService;
        this.permissionManagementUseCase = permissionManagementUseCase;
        this.revokeMembershipUseCase = revokeMembershipUseCase;
    }

    @GetMapping
    List<UserResponse> list(@CurrentUser AuthenticatedUser user) {
        userQueryService.requireCanViewAssignmentCandidates(user.tenantId(), user.userId());
        return userQueryService.listByTenant(user.tenantId())
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    /** Revoca la membresía de un usuario en la empresa del solicitante (solo ADMIN). */
    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revokeMembership(@CurrentUser AuthenticatedUser user,
                          @PathVariable UUID userId) {
        user.requireAdmin();
        revokeMembershipUseCase.revoke(user.tenantId(), userId, user.userId());
    }

    /** Habilita los permisos de administración del usuario indicado. */
    @PostMapping("/{userId}/permissions/enable")
    UserResponse enablePermissions(@CurrentUser AuthenticatedUser user,
                                   @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enable(user.tenantId(), userId));
    }

    /** Deshabilita los permisos de administración del usuario indicado. */
    @PostMapping("/{userId}/permissions/disable")
    UserResponse disablePermissions(@CurrentUser AuthenticatedUser user,
                                    @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disable(user.tenantId(), userId));
    }

    /** Habilita a un miembro para crear y gestionar el personal de la empresa. */
    @PostMapping("/{userId}/personnel-creation/enable")
    UserResponse enablePersonnelCreation(@CurrentUser AuthenticatedUser user,
                                         @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.enablePersonnelCreation(user.tenantId(), userId));
    }

    /** Revoca el permiso de creación y gestión de personal del usuario indicado. */
    @PostMapping("/{userId}/personnel-creation/disable")
    UserResponse disablePersonnelCreation(@CurrentUser AuthenticatedUser user,
                                          @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.disablePersonnelCreation(user.tenantId(), userId));
    }

    /** Habilita a un miembro para consultar candidatos a asignación de proyectos. */
    @PostMapping("/{userId}/assignment-candidates-view/enable")
    UserResponse enableAssignmentCandidatesView(@CurrentUser AuthenticatedUser user,
                                                @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.enableAssignmentCandidatesView(user.tenantId(), userId));
    }

    /** Revoca el permiso de consultar candidatos a asignación del usuario indicado. */
    @PostMapping("/{userId}/assignment-candidates-view/disable")
    UserResponse disableAssignmentCandidatesView(@CurrentUser AuthenticatedUser user,
                                                 @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.disableAssignmentCandidatesView(user.tenantId(), userId));
    }

    /** Habilita a un trabajador para crear tareas en los proyectos asignados. */
    @PostMapping("/{userId}/task-creation/enable")
    UserResponse enableTaskCreation(@CurrentUser AuthenticatedUser user,
                                    @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.enableTaskCreation(user.tenantId(), userId));
    }

    /** Revoca el permiso de creación de tareas del usuario indicado. */
    @PostMapping("/{userId}/task-creation/disable")
    UserResponse disableTaskCreation(@CurrentUser AuthenticatedUser user,
                                     @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.disableTaskCreation(user.tenantId(), userId));
    }

    /** Habilita a un MEMBER para editar/eliminar entradas de la bitácora. */
    @PostMapping("/{userId}/site-log-management/enable")
    UserResponse enableSiteLogManagement(@CurrentUser AuthenticatedUser user,
                                         @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.enableSiteLogManagement(user.tenantId(), userId));
    }

    /** Revoca el permiso de gestionar la bitácora del usuario indicado. */
    @PostMapping("/{userId}/site-log-management/disable")
    UserResponse disableSiteLogManagement(@CurrentUser AuthenticatedUser user,
                                          @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(
                permissionManagementUseCase.disableSiteLogManagement(user.tenantId(), userId));
    }


    @PostMapping("/{userId}/project-budget-management/enable")
    UserResponse enableProjectBudgetManagement(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableProjectBudgetManagement(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/project-budget-management/disable")
    UserResponse disableProjectBudgetManagement(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableProjectBudgetManagement(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-view/enable")
    UserResponse enableInventoryView(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableInventoryView(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-view/disable")
    UserResponse disableInventoryView(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableInventoryView(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-costs-view/enable")
    UserResponse enableInventoryCostsView(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableInventoryCostsView(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-costs-view/disable")
    UserResponse disableInventoryCostsView(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableInventoryCostsView(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-purchases-manage/enable")
    UserResponse enableInventoryPurchasesManage(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableInventoryPurchasesManage(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-purchases-manage/disable")
    UserResponse disableInventoryPurchasesManage(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableInventoryPurchasesManage(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-consumption-register/enable")
    UserResponse enableInventoryConsumptionRegister(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableInventoryConsumptionRegister(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-consumption-register/disable")
    UserResponse disableInventoryConsumptionRegister(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableInventoryConsumptionRegister(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-purchases-reverse/enable")
    UserResponse enableInventoryPurchasesReverse(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableInventoryPurchasesReverse(user.tenantId(), userId));
    }

    @PostMapping("/{userId}/inventory-purchases-reverse/disable")
    UserResponse disableInventoryPurchasesReverse(@CurrentUser AuthenticatedUser user, @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableInventoryPurchasesReverse(user.tenantId(), userId));
    }

    /** Habilita a un MEMBER para crear proyectos en la empresa de su membresía. */
    @PostMapping("/{userId}/cross-tenant-project-creation/enable")
    UserResponse enableCrossTenantProjectCreation(@CurrentUser AuthenticatedUser user,
                                                  @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.enableCrossTenantProjectCreation(
                user.tenantId(), user.userId(), userId));
    }

    /** Revoca el permiso de crear proyectos en la empresa de la membresía. */
    @PostMapping("/{userId}/cross-tenant-project-creation/disable")
    UserResponse disableCrossTenantProjectCreation(@CurrentUser AuthenticatedUser user,
                                                   @PathVariable UUID userId) {
        user.requireAdmin();
        return UserResponse.from(permissionManagementUseCase.disableCrossTenantProjectCreation(
                user.tenantId(), user.userId(), userId));
    }
}
