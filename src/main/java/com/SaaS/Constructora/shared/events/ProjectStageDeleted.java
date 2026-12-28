package com.SaaS.Constructora.shared.events;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Evento publicado cuando se elimina una etapa junto con sus tareas terminadas.
 * Lleva los títulos de las tareas para que la bitácora deje constancia sin
 * consultar tablas del módulo de proyectos.
 */
public record ProjectStageDeleted(
        UUID eventId,
        UUID tenantId,
        UUID projectId,
        UUID stageId,
        UUID actorUserId,
        String stageName,
        List<String> deletedTaskTitles,
        LocalDateTime occurredAt
) {
    public ProjectStageDeleted {
        deletedTaskTitles = List.copyOf(deletedTaskTitles);
    }
}
