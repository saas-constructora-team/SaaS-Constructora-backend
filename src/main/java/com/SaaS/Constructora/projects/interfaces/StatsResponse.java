package com.SaaS.Constructora.projects.interfaces;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Contrato único del apartado de estadísticas. El backend agrega y el frontend
 * solo visualiza: ningún cálculo de negocio se reparte entre capas.
 *
 * @param companyId      tenant del usuario autenticado (la "empresa" de la SaaS).
 * @param summary        indicadores globales del alcance solicitado.
 * @param tasksByStage   distribución de tareas por etapa.
 * @param tasksByStatus  distribución de tareas por estado configurado.
 * @param projectsByStatus distribución de proyectos por estado.
 * @param tasksByProject volumen de tareas por proyecto.
 * @param projectProgress avance y carga de trabajo de cada proyecto visible.
 */
public record StatsResponse(
        UUID companyId,
        Summary summary,
        List<MetricValue> tasksByStage,
        List<MetricValue> tasksByStatus,
        List<MetricValue> projectsByStatus,
        List<MetricValue> tasksByProject,
        List<ProjectProgress> projectProgress
) {

    /** KPIs de la tarjeta superior. Los importes vienen en miles de pesos. */
    public record Summary(
            int totalProjects,
            int activeProjects,
            int totalStages,
            int totalTasks,
            int completedTasks,
            int lateTasks,
            int tasksWithoutStage,
            double completionRate,
            BigDecimal estimatedBudgetThousands
    ) { }

    /** Par label/valor para barras, donas y leyendas. `color` puede ser un token Sage o un hex. */
    public record MetricValue(String key, String label, long value, String color) { }

    /** Avance de un proyecto dentro del alcance consultado. */
    public record ProjectProgress(
            UUID projectId,
            String name,
            String status,
            String currentStage,
            int totalTasks,
            int completedTasks,
            double progressPercent
    ) { }
}
