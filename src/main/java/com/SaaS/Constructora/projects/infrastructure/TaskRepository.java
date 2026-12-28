package com.SaaS.Constructora.projects.infrastructure;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByTenantIdAndProjectIdOrderByCreatedAtDesc(UUID tenantId, UUID projectId);

    /** Lectura acotada para el tablero; el orden se define en el Pageable del servicio. */
    List<Task> findByTenantIdAndProjectIdIn(
            UUID tenantId, Collection<UUID> projectIds, Pageable pageable);

    /** Lectura sin paginar para agregaciones; el servicio resuelve primero la visibilidad. */
    List<Task> findByTenantIdAndProjectIdIn(UUID tenantId, Collection<UUID> projectIds);

    /** Tarea por ID siempre dentro del tenant del usuario autenticado. */
    Optional<Task> findByIdAndTenantId(UUID id, UUID tenantId);

    /** Tareas de una etapa, siempre dentro del tenant y del proyecto. */
    List<Task> findByTenantIdAndProjectIdAndStageId(UUID tenantId, UUID projectId, UUID stageId);

    boolean existsByTenantIdAndProjectIdAndStatusId(
            UUID tenantId, UUID projectId, UUID statusId);
}
