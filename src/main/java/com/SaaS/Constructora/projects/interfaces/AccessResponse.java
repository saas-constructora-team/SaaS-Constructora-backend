package com.SaaS.Constructora.projects.interfaces;

import java.util.List;
import java.util.UUID;

/**
 * Respuesta de GET /api/projects/access: empresas activas con sus capacidades
 * efectivas y todos los proyectos visibles del usuario en esas empresas.
 * Permite deducir la empresa del proyecto elegido en el frontend.
 */
public record AccessResponse(
        List<TenantAccess> tenants,
        List<ProjectAccess> projects
) {

    public record TenantAccess(
            UUID tenantId,
            String name,
            String role,
            Capabilities capabilities
    ) {}

    /** Capacidades efectivas de la membresía, idénticas a las reglas del dominio. */
    public record Capabilities(
            boolean administerUsers,
            boolean managePermissions,
            boolean createProjects,
            boolean deleteProjects,
            boolean managePersonnel,
            boolean manageSiteLog,
            boolean viewAssignmentCandidates,
            boolean createTasks,
            boolean viewInventory
    ) {}

    public record ProjectAccess(
            UUID id,
            UUID tenantId,
            String name,
            UUID currentStageId
    ) {}
}
