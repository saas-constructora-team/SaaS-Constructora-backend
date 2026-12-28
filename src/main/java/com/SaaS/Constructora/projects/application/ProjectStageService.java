package com.SaaS.Constructora.projects.application;
import com.SaaS.Constructora.projects.domain.StageColor;
import com.SaaS.Constructora.projects.infrastructure.ProjectStage;
import com.SaaS.Constructora.projects.infrastructure.ProjectStageRepository;
import com.SaaS.Constructora.projects.infrastructure.Task;
import com.SaaS.Constructora.projects.infrastructure.TaskRepository;
import com.SaaS.Constructora.projects.infrastructure.TaskStatus;
import com.SaaS.Constructora.projects.infrastructure.TaskStatusRepository;
import com.SaaS.Constructora.projects.interfaces.CreateProjectStageRequest;
import com.SaaS.Constructora.projects.interfaces.ProjectStageResponse;
import com.SaaS.Constructora.projects.interfaces.UpdateProjectStageRequest;
import com.SaaS.Constructora.projects.interfaces.ReorderStagesRequest;
import com.SaaS.Constructora.projects.interfaces.UpdateStageColorsRequest;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.shared.events.ProjectChanged;
import com.SaaS.Constructora.shared.events.ProjectStageClosed;
import com.SaaS.Constructora.shared.events.ProjectStageDeleted;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Casos de uso de las etapas de un proyecto. El acceso se delega en
 * {@link ProjectService}: ADMIN ve todos los proyectos y MEMBER solo los
 * proyectos que tiene asignados.
 */
@Service
public class ProjectStageService {

    private final ProjectStageRepository repository;
    private final ProjectService projectService;
    private final ApplicationEventPublisher events;
    private final TaskRepository taskRepository;
    private final TaskStatusRepository statusRepository;

    public ProjectStageService(ProjectStageRepository repository, ProjectService projectService,
                               ApplicationEventPublisher events, TaskRepository taskRepository,
                               TaskStatusRepository statusRepository) {
        this.repository = repository;
        this.projectService = projectService;
        this.events = events;
        this.taskRepository = taskRepository;
        this.statusRepository = statusRepository;
    }

    @Transactional(readOnly = true)
    public List<ProjectStageResponse> list(UUID tenantId, UUID projectId,
                                           UUID userId, Role role) {
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);
        return repository.findByTenantIdAndProjectIdOrderByStageOrderAsc(tenantId, projectId)
                .stream()
                .map(ProjectStageResponse::from)
                .toList();
    }

    @Transactional
    public ProjectStageResponse create(UUID tenantId, UUID projectId, UUID userId, Role role,
                                       CreateProjectStageRequest request) {
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);

        int nextOrder = repository.findMaxStageOrder(tenantId, projectId) + 1;
        StageColor color = request.color() == null ? StageColor.SAGE : request.color();
        ProjectStage saved = repository.save(
                new ProjectStage(tenantId, projectId, request.name(), nextOrder, color));
        events.publishEvent(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.STAGE, saved.getId(), userId));
        return ProjectStageResponse.from(saved);
    }

    @Transactional
    public ProjectStageResponse update(UUID tenantId, UUID projectId, UUID stageId,
                                       UUID userId, Role role,
                                       UpdateProjectStageRequest request) {
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);
        ProjectStage stage = requireStage(tenantId, projectId, stageId);
        try {
            if (!stage.getName().equals(request.name())) {
                stage.rename(request.name());
            }
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        if (request.color() != null) {
            stage.changeColor(request.color());
        }
        events.publishEvent(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.STAGE, stageId, userId));
        return ProjectStageResponse.from(stage);
    }

    /**
     * Cambia el color de varias etapas en una sola transacción. El tablero
     * agrupa etapas del mismo nombre de distintos proyectos: o se guardan todos
     * los colores o no se guarda ninguno.
     */
    @Transactional
    public void updateColors(UUID tenantId, UUID userId, Role role,
                             UpdateStageColorsRequest request) {
        Set<UUID> projectIds = new LinkedHashSet<>();
        for (UpdateStageColorsRequest.StageColorUpdate update : request.stages()) {
            projectIds.add(update.projectId());
        }
        for (UUID projectId : projectIds) {
            projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);
        }

        Map<UUID, UUID> representativeStageByProject = new LinkedHashMap<>();
        for (UpdateStageColorsRequest.StageColorUpdate update : request.stages()) {
            ProjectStage stage = requireStage(tenantId, update.projectId(), update.stageId());
            stage.changeColor(update.color());
            representativeStageByProject.putIfAbsent(update.projectId(), stage.getId());
        }

        // Un aviso por proyecto alcanza a todas las sesiones conectadas a él.
        for (Map.Entry<UUID, UUID> entry : representativeStageByProject.entrySet()) {
            events.publishEvent(ProjectChanged.of(tenantId, entry.getKey(),
                    ProjectChanged.STAGE, entry.getValue(), userId));
        }
    }

    /**
     * Reordena todas las etapas del proyecto en una sola transacción. El envío
     * debe contener la lista completa sin repetidos: con eso se valida que un
     * orden parcial o una etapa de otro proyecto no deje huecos ni duplicados.
     * Los valores temporales negativos evitan chocar con la restricción única
     * de (tenant, proyecto, orden) mientras se reasignan los definitivos.
     */
    @Transactional
    public void reorder(UUID tenantId, UUID projectId, UUID userId, Role role,
                        ReorderStagesRequest request) {
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);

        List<ProjectStage> current =
                repository.findByTenantIdAndProjectIdOrderByStageOrderAsc(tenantId, projectId);
        List<UUID> requested = request.stageIds();
        Set<UUID> currentIds = new HashSet<>();
        for (ProjectStage stage : current) {
            currentIds.add(stage.getId());
        }
        if (requested == null || requested.size() != currentIds.size()
                || new HashSet<>(requested).size() != requested.size()
                || !new HashSet<>(requested).equals(currentIds)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El orden debe incluir todas las etapas del proyecto una sola vez");
        }

        Map<UUID, ProjectStage> byId = new LinkedHashMap<>();
        for (ProjectStage stage : current) {
            byId.put(stage.getId(), stage);
        }
        for (int i = 0; i < requested.size(); i++) {
            byId.get(requested.get(i)).reorder(-(i + 1));
        }
        repository.flush();

        for (int i = 0; i < requested.size(); i++) {
            byId.get(requested.get(i)).reorder(i + 1);
        }
        repository.flush();

        events.publishEvent(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.STAGE, requested.getFirst(), userId));
    }

    /** Cierra la etapa y publica los eventos que consumen auditoría y realtime. */
    @Transactional
    public ProjectStageResponse close(UUID tenantId, UUID projectId, UUID stageId,
                                      UUID userId, Role role) {
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);
        ProjectStage stage = requireStage(tenantId, projectId, stageId);
        try {
            stage.close();
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        events.publishEvent(new ProjectStageClosed(
                UUID.randomUUID(), tenantId, projectId, stage.getId(), userId,
                stage.getName(), stage.getStageOrder(), stage.getClosedAt()));
        events.publishEvent(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.STAGE, stage.getId(), userId));
        return ProjectStageResponse.from(stage);
    }

    /**
     * Elimina la etapa. Si tiene tareas sin terminar responde 409; si todas sus
     * tareas están en el estado del sistema «Terminado», las borra junto con la
     * etapa y publica {@link ProjectStageDeleted} para que la bitácora lo registre.
     */
    @Transactional
    public void delete(UUID tenantId, UUID projectId, UUID stageId,
                       UUID userId, Role role) {
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);
        ProjectStage stage = requireStage(tenantId, projectId, stageId);
        List<Task> tasks = taskRepository.findByTenantIdAndProjectIdAndStageId(
                tenantId, projectId, stageId);
        if (!tasks.isEmpty()) {
            Set<UUID> finishedStatusIds = statusRepository
                    .findByTenantIdAndProjectIdOrderByStatusOrderAsc(tenantId, projectId)
                    .stream()
                    .filter(TaskStatus::isSystemStatus)
                    .map(TaskStatus::getId)
                    .collect(Collectors.toSet());
            boolean hasTasksInProgress = tasks.stream()
                    .anyMatch(task -> !finishedStatusIds.contains(task.getStatusId()));
            if (hasTasksInProgress) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No se puede eliminar la etapa porque hay tareas realizándose");
            }
            // Los adjuntos de cada tarea se borran en cascada por la FK de task_attachments.
            taskRepository.deleteAll(tasks);
        }
        repository.delete(stage);
        if (!tasks.isEmpty()) {
            events.publishEvent(new ProjectStageDeleted(
                    UUID.randomUUID(), tenantId, projectId, stage.getId(), userId,
                    stage.getName(), tasks.stream().map(Task::getTitle).toList(),
                    LocalDateTime.now()));
        }
        events.publishEvent(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.STAGE, stage.getId(), userId));
    }

    private ProjectStage requireStage(UUID tenantId, UUID projectId, UUID stageId) {
        return repository.findByIdAndTenantIdAndProjectId(stageId, tenantId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Etapa no encontrada"));
    }
}
