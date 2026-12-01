package com.SaaS.Constructora.projects.application;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.domain.ProjectStatus;
import com.SaaS.Constructora.projects.infrastructure.Project;
import com.SaaS.Constructora.projects.infrastructure.ProjectRepository;
import com.SaaS.Constructora.projects.infrastructure.ProjectStage;
import com.SaaS.Constructora.projects.infrastructure.ProjectStageRepository;
import com.SaaS.Constructora.projects.infrastructure.Task;
import com.SaaS.Constructora.projects.infrastructure.TaskRepository;
import com.SaaS.Constructora.projects.infrastructure.TaskStatus;
import com.SaaS.Constructora.projects.infrastructure.TaskStatusRepository;
import com.SaaS.Constructora.projects.interfaces.StatsResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Agregaciones del apartado de estadísticas. Toda lectura lleva el tenant del
 * JWT y usa el mismo contracto de visibilidad que el tablero: un MEMBER solo
 * ve los proyectos que tiene asignados. El frontend recibe datos ya calculados.
 */
@Service
public class StatsService {

    private final ProjectRepository projectRepository;
    private final ProjectStageRepository stageRepository;
    private final TaskRepository taskRepository;
    private final TaskStatusRepository statusRepository;
    private final ProjectService projectService;

    public StatsService(ProjectRepository projectRepository,
                        ProjectStageRepository stageRepository,
                        TaskRepository taskRepository,
                        TaskStatusRepository statusRepository,
                        ProjectService projectService) {
        this.projectRepository = projectRepository;
        this.stageRepository = stageRepository;
        this.taskRepository = taskRepository;
        this.statusRepository = statusRepository;
        this.projectService = projectService;
    }

    @Transactional(readOnly = true)
    public StatsResponse get(UUID tenantId, UUID userId, Role role, UUID projectId) {
        List<UUID> visibleIds = resolveVisibleIds(tenantId, userId, role, projectId);
        if (visibleIds.isEmpty()) {
            return empty(tenantId);
        }

        List<Project> projects = projectRepository.findByTenantIdAndIdIn(tenantId, visibleIds);
        List<ProjectStage> stages =
                stageRepository.findByTenantIdAndProjectIdInOrderByStageOrderAsc(tenantId, visibleIds);
        List<TaskStatus> statuses =
                statusRepository.findByTenantIdAndProjectIdInOrderByStatusOrderAsc(tenantId, visibleIds);
        List<Task> tasks = taskRepository.findByTenantIdAndProjectIdIn(tenantId, visibleIds);

        Map<UUID, ProjectStage> stagesById = stages.stream()
                .collect(Collectors.toMap(ProjectStage::getId, Function.identity()));
        Map<UUID, TaskStatus> statusesById = statuses.stream()
                .collect(Collectors.toMap(TaskStatus::getId, Function.identity()));
        Map<UUID, List<Task>> tasksByProject = tasks.stream()
                .collect(Collectors.groupingBy(Task::getProjectId));

        LocalDate today = LocalDate.now();
        int completed = 0;
        int late = 0;
        int withoutStage = 0;
        for (Task task : tasks) {
            TaskStatus status = statusesById.get(task.getStatusId());
            boolean done = status != null && status.isSystemStatus();
            if (done) {
                completed++;
            } else if (task.getFechaFinPrevista() != null
                    && task.getFechaFinPrevista().isBefore(today)) {
                late++;
            }
            if (task.getStageId() == null) {
                withoutStage++;
            }
        }

        int totalTasks = tasks.size();
        long activeProjects = projects.stream()
                .filter(project -> project.getStatus() == ProjectStatus.ACTIVE)
                .count();
        BigDecimal budget = projects.stream()
                .map(Project::getEstimatedBudgetThousands)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        StatsResponse.Summary summary = new StatsResponse.Summary(
                projects.size(),
                (int) activeProjects,
                stages.size(),
                totalTasks,
                completed,
                late,
                withoutStage,
                percent(completed, totalTasks),
                budget);

        return new StatsResponse(
                tenantId,
                summary,
                tasksByStage(tasks, stages, withoutStage),
                tasksByStatus(tasks, statuses),
                projectsByStatus(projects),
                tasksByProject(tasksByProject, projects),
                projectProgress(projects, tasksByProject, stagesById, statusesById));
    }

    /** Resuelve el alcance una sola vez y rechaza un proyecto de otro tenant como 404. */
    private List<UUID> resolveVisibleIds(UUID tenantId, UUID userId, Role role, UUID projectId) {
        if (projectId == null) {
            return projectService.listVisibleProjectIds(tenantId, userId, role);
        }
        projectService.ensureUserCanAccessProject(projectId, tenantId, userId, role);
        return List.of(projectId);
    }

    private List<StatsResponse.MetricValue> tasksByStage(List<Task> tasks,
                                                         List<ProjectStage> stages,
                                                         int withoutStage) {
        Map<UUID, Long> counts = tasks.stream()
                .filter(task -> task.getStageId() != null)
                .collect(Collectors.groupingBy(Task::getStageId, Collectors.counting()));

        List<StatsResponse.MetricValue> values = new ArrayList<>();
        stages.stream()
                .sorted(Comparator.comparingInt(ProjectStage::getStageOrder))
                .forEach(stage -> values.add(new StatsResponse.MetricValue(
                        stage.getId().toString(),
                        shortLabel(stage.getName()),
                        counts.getOrDefault(stage.getId(), 0L),
                        stage.getColor() == null ? null : stage.getColor().name())));
        if (withoutStage > 0) {
            values.add(new StatsResponse.MetricValue(
                    "NONE", "Sin etapa", withoutStage, null));
        }
        return values;
    }

    private List<StatsResponse.MetricValue> tasksByStatus(List<Task> tasks,
                                                          List<TaskStatus> statuses) {
        Map<UUID, Long> counts = tasks.stream()
                .collect(Collectors.groupingBy(Task::getStatusId, Collectors.counting()));
        return statuses.stream()
                .sorted(Comparator.comparingInt(TaskStatus::getStatusOrder))
                .map(status -> new StatsResponse.MetricValue(
                        status.getId().toString(),
                        shortLabel(status.getName()),
                        counts.getOrDefault(status.getId(), 0L),
                        status.getColor()))
                .toList();
    }

    private List<StatsResponse.MetricValue> projectsByStatus(List<Project> projects) {
        Map<ProjectStatus, Long> counts = projects.stream()
                .collect(Collectors.groupingBy(Project::getStatus, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new StatsResponse.MetricValue(
                        entry.getKey().name(),
                        entry.getKey().name(),
                        entry.getValue(),
                        projectStatusToken(entry.getKey())))
                .toList();
    }

    private List<StatsResponse.MetricValue> tasksByProject(
            Map<UUID, List<Task>> tasksByProject, List<Project> projects) {
        return projects.stream()
                .map(project -> new StatsResponse.MetricValue(
                        project.getId().toString(),
                        shortLabel(project.getName()),
                        (long) tasksByProject.getOrDefault(project.getId(), List.of()).size(),
                        null))
                .sorted(Comparator.comparingLong(StatsResponse.MetricValue::value).reversed()
                        .thenComparing(StatsResponse.MetricValue::label))
                .toList();
    }

    private List<StatsResponse.ProjectProgress> projectProgress(
            List<Project> projects,
            Map<UUID, List<Task>> tasksByProject,
            Map<UUID, ProjectStage> stagesById,
            Map<UUID, TaskStatus> statusesById) {
        return projects.stream()
                .sorted(Comparator.comparing(Project::getName, String.CASE_INSENSITIVE_ORDER))
                .map(project -> {
                    List<Task> projectTasks = tasksByProject.getOrDefault(project.getId(), List.of());
                    int done = (int) projectTasks.stream()
                            .filter(task -> {
                                TaskStatus status = statusesById.get(task.getStatusId());
                                return status != null && status.isSystemStatus();
                            })
                            .count();
                    ProjectStage current = project.getCurrentStageId() == null
                            ? null : stagesById.get(project.getCurrentStageId());
                    return new StatsResponse.ProjectProgress(
                            project.getId(),
                            project.getName(),
                            project.getStatus().name(),
                            current == null ? null : current.getName(),
                            projectTasks.size(),
                            done,
                            percent(done, projectTasks.size()));
                })
                .toList();
    }

    private static StatsResponse empty(UUID tenantId) {
        return new StatsResponse(
                tenantId,
                new StatsResponse.Summary(0, 0, 0, 0, 0, 0, 0, 0, BigDecimal.ZERO),
                List.of(), List.of(), List.of(), List.of(), List.of());
    }

    private static double percent(int part, int total) {
        return total == 0 ? 0 : Math.round(part * 10_000.0 / total) / 100.0;
    }

    private static String projectStatusToken(ProjectStatus status) {
        return switch (status) {
            case ACTIVE -> "ACCENT";
        };
    }

    private static String shortLabel(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }
        return value.length() <= 30 ? value : value.substring(0, 27) + "…";
    }
}
