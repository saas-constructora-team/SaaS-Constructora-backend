package com.SaaS.Constructora.identity.domain;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidad de dominio que representa la pertenencia de un usuario a un tenant con rol específico.
 * Es la única fuente de verdad para la relación (user, tenant, role).
 */
public class Membership {

    private final UUID id;
    private final UUID userId;
    private final UUID tenantId;
    private final Role role;
    private final MembershipStatus status;
    private final boolean active;
    private final boolean personnelCreationAllowed;
    private final boolean assignmentCandidatesViewAllowed;
    private final boolean taskCreationAllowed;
    private final boolean siteLogManagementAllowed;
    private final boolean inventoryViewAllowed;
    private final boolean inventoryCostsViewAllowed;
    private final boolean inventoryPurchasesManageAllowed;
    private final boolean inventoryConsumptionRegisterAllowed;
    private final boolean inventoryPurchasesReverseAllowed;
    private final boolean projectBudgetManageAllowed;
    private final boolean crossTenantProjectCreationAllowed;
    private final LocalDateTime createdAt;

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, boolean active, LocalDateTime createdAt) {
        this(id, userId, tenantId, role, MembershipStatus.ACTIVE, active, false, false, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, boolean active,
                      boolean personnelCreationAllowed, LocalDateTime createdAt) {
        this(id, userId, tenantId, role, MembershipStatus.ACTIVE, active,
                personnelCreationAllowed, false, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, MembershipStatus status,
                      boolean active, boolean personnelCreationAllowed, LocalDateTime createdAt) {
        this(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, false, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, MembershipStatus status,
                      boolean active, boolean personnelCreationAllowed,
                      boolean assignmentCandidatesViewAllowed, LocalDateTime createdAt) {
        this(id, userId, tenantId, role, status, active, personnelCreationAllowed,
                assignmentCandidatesViewAllowed, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, MembershipStatus status,
                      boolean active, boolean personnelCreationAllowed,
                      boolean assignmentCandidatesViewAllowed, boolean taskCreationAllowed,
                      LocalDateTime createdAt) {
        this(id, userId, tenantId, role, status, active, personnelCreationAllowed,
                assignmentCandidatesViewAllowed, taskCreationAllowed, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, MembershipStatus status,
                      boolean active, boolean personnelCreationAllowed,
                      boolean assignmentCandidatesViewAllowed, boolean taskCreationAllowed,
                      boolean siteLogManagementAllowed, LocalDateTime createdAt) {
        this(id, userId, tenantId, role, status, active, personnelCreationAllowed,
                assignmentCandidatesViewAllowed, taskCreationAllowed, siteLogManagementAllowed,
                false, false, false, false, false, false, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, MembershipStatus status,
                      boolean active, boolean personnelCreationAllowed,
                      boolean assignmentCandidatesViewAllowed, boolean taskCreationAllowed,
                      boolean siteLogManagementAllowed,
                      boolean inventoryViewAllowed, boolean inventoryCostsViewAllowed,
                      boolean inventoryPurchasesManageAllowed, boolean inventoryConsumptionRegisterAllowed,
                      boolean inventoryPurchasesReverseAllowed, boolean projectBudgetManageAllowed,
                      LocalDateTime createdAt) {
        this(id, userId, tenantId, role, status, active, personnelCreationAllowed,
                assignmentCandidatesViewAllowed, taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed, inventoryPurchasesManageAllowed,
                inventoryConsumptionRegisterAllowed, inventoryPurchasesReverseAllowed,
                projectBudgetManageAllowed, false, createdAt);
    }

    public Membership(UUID id, UUID userId, UUID tenantId, Role role, MembershipStatus status,
                      boolean active, boolean personnelCreationAllowed,
                      boolean assignmentCandidatesViewAllowed, boolean taskCreationAllowed,
                      boolean siteLogManagementAllowed,
                      boolean inventoryViewAllowed, boolean inventoryCostsViewAllowed,
                      boolean inventoryPurchasesManageAllowed, boolean inventoryConsumptionRegisterAllowed,
                      boolean inventoryPurchasesReverseAllowed, boolean projectBudgetManageAllowed,
                      boolean crossTenantProjectCreationAllowed, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.tenantId = tenantId;
        this.role = role;
        this.status = status;
        this.active = active;
        this.personnelCreationAllowed = personnelCreationAllowed;
        this.assignmentCandidatesViewAllowed = assignmentCandidatesViewAllowed;
        this.taskCreationAllowed = taskCreationAllowed;
        this.siteLogManagementAllowed = siteLogManagementAllowed;
        this.inventoryViewAllowed = inventoryViewAllowed;
        this.inventoryCostsViewAllowed = inventoryCostsViewAllowed;
        this.inventoryPurchasesManageAllowed = inventoryPurchasesManageAllowed;
        this.inventoryConsumptionRegisterAllowed = inventoryConsumptionRegisterAllowed;
        this.inventoryPurchasesReverseAllowed = inventoryPurchasesReverseAllowed;
        this.projectBudgetManageAllowed = projectBudgetManageAllowed;
        this.crossTenantProjectCreationAllowed = crossTenantProjectCreationAllowed;
        this.createdAt = createdAt;
    }

    /**
     * Crea una membresía pendiente de aceptación. La invitación se emite por
     * separado y el usuario todavía no puede autenticarse en este tenant.
     */
    public static Membership invited(UUID id, UUID userId, UUID tenantId, Role role,
                                     boolean personnelCreationAllowed, LocalDateTime createdAt) {
        return invited(id, userId, tenantId, role, personnelCreationAllowed, false, createdAt);
    }

    public static Membership invited(UUID id, UUID userId, UUID tenantId, Role role,
                                     boolean personnelCreationAllowed,
                                     boolean assignmentCandidatesViewAllowed,
                                     LocalDateTime createdAt) {
        return invited(id, userId, tenantId, role, personnelCreationAllowed,
                assignmentCandidatesViewAllowed, false, createdAt);
    }

    public static Membership invited(UUID id, UUID userId, UUID tenantId, Role role,
                                     boolean personnelCreationAllowed,
                                     boolean assignmentCandidatesViewAllowed,
                                     boolean taskCreationAllowed, LocalDateTime createdAt) {
        return invited(id, userId, tenantId, role, personnelCreationAllowed,
                assignmentCandidatesViewAllowed, taskCreationAllowed, false, createdAt);
    }

    public static Membership invited(UUID id, UUID userId, UUID tenantId, Role role,
                                     boolean personnelCreationAllowed,
                                     boolean assignmentCandidatesViewAllowed,
                                     boolean taskCreationAllowed, boolean siteLogManagementAllowed,
                                     LocalDateTime createdAt) {
        return new Membership(id, userId, tenantId, role, MembershipStatus.INVITED,
                true, personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                false, false, false, false, false, false, false, createdAt);
    }

    /**
     * Devuelve una copia de esta membresía con el rol indicado.
     * La entidad es inmutable: los cambios de permisos crean una nueva instancia.
     */
    public Membership withRole(Role newRole) {
        return new Membership(id, userId, tenantId, newRole, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /** Devuelve una copia con el permiso de creación de personal actualizado. */
    public Membership withPersonnelCreationPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active, allowed,
                assignmentCandidatesViewAllowed, taskCreationAllowed,
                siteLogManagementAllowed, inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /** Devuelve una copia con el permiso de consultar candidatos a asignación actualizado. */
    public Membership withAssignmentCandidatesViewPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, allowed, taskCreationAllowed,
                siteLogManagementAllowed, inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /** Devuelve una copia con el permiso de creación de tareas actualizado. */
    public Membership withTaskCreationPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed, allowed,
                siteLogManagementAllowed, inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /** Devuelve una copia con el permiso de gestionar la bitácora actualizado. */
    public Membership withSiteLogManagementPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, allowed, inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    public Membership withInventoryViewPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                allowed, inventoryCostsViewAllowed, inventoryPurchasesManageAllowed,
                inventoryConsumptionRegisterAllowed, inventoryPurchasesReverseAllowed,
                projectBudgetManageAllowed, crossTenantProjectCreationAllowed, createdAt);
    }

    public Membership withInventoryCostsViewPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, allowed, inventoryPurchasesManageAllowed,
                inventoryConsumptionRegisterAllowed, inventoryPurchasesReverseAllowed,
                projectBudgetManageAllowed, crossTenantProjectCreationAllowed, createdAt);
    }

    public Membership withInventoryPurchasesManagePermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed, allowed,
                inventoryConsumptionRegisterAllowed, inventoryPurchasesReverseAllowed,
                projectBudgetManageAllowed, crossTenantProjectCreationAllowed, createdAt);
    }

    public Membership withInventoryConsumptionRegisterPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed, inventoryPurchasesManageAllowed,
                allowed, inventoryPurchasesReverseAllowed,
                projectBudgetManageAllowed, crossTenantProjectCreationAllowed, createdAt);
    }

    public Membership withInventoryPurchasesReversePermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed, inventoryPurchasesManageAllowed,
                inventoryConsumptionRegisterAllowed, allowed,
                projectBudgetManageAllowed, crossTenantProjectCreationAllowed, createdAt);
    }

    public Membership withProjectBudgetManagePermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed, inventoryPurchasesManageAllowed,
                inventoryConsumptionRegisterAllowed, inventoryPurchasesReverseAllowed,
                allowed, crossTenantProjectCreationAllowed, createdAt);
    }

    /** Devuelve una copia con el permiso de crear proyectos en este tenant actualizado. */
    public Membership withCrossTenantProjectCreationPermission(boolean allowed) {
        return new Membership(id, userId, tenantId, role, status, active,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed, inventoryPurchasesManageAllowed,
                inventoryConsumptionRegisterAllowed, inventoryPurchasesReverseAllowed,
                projectBudgetManageAllowed, allowed, createdAt);
    }

    /**
     * Devuelve una copia sin acceso al tenant. Conserva el estado y los permisos
     * registrados, pero deshabilita la membresía; las invitaciones pendientes se
     * invalidan por separado al revocar.
     */
    public Membership revoked() {
        return new Membership(id, userId, tenantId, role, status, false,
                personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /** Devuelve una copia lista para volver a invitar a una membresía no activa. */
    public Membership reinvited() {
        return new Membership(id, userId, tenantId, role, MembershipStatus.INVITED,
                true, personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /** Activa la membresía cuando la persona acepta la invitación. */
    public Membership activate() {
        return new Membership(id, userId, tenantId, role, MembershipStatus.ACTIVE,
                true, personnelCreationAllowed, assignmentCandidatesViewAllowed,
                taskCreationAllowed, siteLogManagementAllowed,
                inventoryViewAllowed, inventoryCostsViewAllowed,
                inventoryPurchasesManageAllowed, inventoryConsumptionRegisterAllowed,
                inventoryPurchasesReverseAllowed, projectBudgetManageAllowed,
                crossTenantProjectCreationAllowed, createdAt);
    }

    /**
     * Una membresía solo da acceso si está activa y su estado es ACTIVE.
     * Las membresías INVITED quedan explícitamente fuera del login y del filtro
     * de validación de tenant.
     */
    public boolean isAccessible() {
        return status == MembershipStatus.ACTIVE && active;
    }

    public boolean isInvited() {
        return status == MembershipStatus.INVITED;
    }

    /**
     * Regla de dominio para crear proyectos en el tenant de esta membresía.
     * Un ADMIN siempre puede; un MEMBER solo si un ADMIN le concedió el permiso
     * puntual en su membresía. El permiso nunca habilita otros tenants.
     */
    public boolean canCreateProjectIn(UUID targetTenantId) {
        return tenantId.equals(Objects.requireNonNull(targetTenantId, "targetTenantId"))
                && (role.isAdmin() || crossTenantProjectCreationAllowed);
    }

    /**
     * Permiso efectivo para crear personal: un ADMIN siempre puede; un MEMBER
     * solo si un ADMIN le habilitó el permiso de forma explícita.
     */
    public boolean canCreatePersonnel() {
        return role.canCreatePersonnel() || personnelCreationAllowed;
    }

    /**
     * Permiso efectivo para consultar candidatos a asignación de proyectos:
     * un ADMIN siempre puede; un MEMBER solo si un ADMIN le habilitó el
     * permiso explícito en su membresía.
     */
    public boolean canViewAssignmentCandidates() {
        return role.canViewAssignmentCandidates() || assignmentCandidatesViewAllowed;
    }

    /**
     * Permiso efectivo para crear tareas: un ADMIN siempre puede; un MEMBER
     * solo si un ADMIN le concedió el permiso puntual en su membresía.
     */
    public boolean canCreateTasks() {
        return role.canCreateTasks() || taskCreationAllowed;
    }

    /**
     * Permiso efectivo para editar o eliminar entradas de la bitácora: un ADMIN
     * siempre puede; un MEMBER solo si un ADMIN se lo concedió.
     */
    public boolean canManageSiteLog() {
        return role.canManageSiteLog() || siteLogManagementAllowed;
    }

    public boolean canViewInventory() {
        return role.isAdmin() || inventoryViewAllowed;
    }

    public boolean canViewInventoryCosts() {
        return role.isAdmin() || inventoryCostsViewAllowed;
    }

    public boolean canManageInventoryPurchases() {
        return role.isAdmin() || inventoryPurchasesManageAllowed;
    }

    public boolean canRegisterInventoryConsumption() {
        return role.isAdmin() || inventoryConsumptionRegisterAllowed;
    }

    public boolean canReverseInventoryPurchases() {
        return role.isAdmin() || inventoryPurchasesReverseAllowed;
    }

    public boolean canManageProjectBudget() {
        return role.isAdmin() || projectBudgetManageAllowed;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public UUID getTenantId() { return tenantId; }
    public Role getRole() { return role; }
    public MembershipStatus getStatus() { return status; }
    public boolean isActive() { return active; }
    public boolean isPersonnelCreationAllowed() { return personnelCreationAllowed; }
    public boolean isAssignmentCandidatesViewAllowed() { return assignmentCandidatesViewAllowed; }
    public boolean isTaskCreationAllowed() { return taskCreationAllowed; }
    public boolean isSiteLogManagementAllowed() { return siteLogManagementAllowed; }
    public boolean isInventoryViewAllowed() { return inventoryViewAllowed; }
    public boolean isInventoryCostsViewAllowed() { return inventoryCostsViewAllowed; }
    public boolean isInventoryPurchasesManageAllowed() { return inventoryPurchasesManageAllowed; }
    public boolean isInventoryConsumptionRegisterAllowed() { return inventoryConsumptionRegisterAllowed; }
    public boolean isInventoryPurchasesReverseAllowed() { return inventoryPurchasesReverseAllowed; }
    public boolean isProjectBudgetManageAllowed() { return projectBudgetManageAllowed; }
    public boolean isCrossTenantProjectCreationAllowed() { return crossTenantProjectCreationAllowed; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
