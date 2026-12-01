package com.SaaS.Constructora.projects;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.application.ProjectService;
import com.SaaS.Constructora.projects.application.StatsService;
import com.SaaS.Constructora.projects.infrastructure.Project;
import com.SaaS.Constructora.projects.infrastructure.ProjectRepository;
import com.SaaS.Constructora.projects.infrastructure.ProjectStage;
import com.SaaS.Constructora.projects.infrastructure.ProjectStageRepository;
import com.SaaS.Constructora.projects.infrastructure.Task;
import com.SaaS.Constructora.projects.infrastructure.TaskRepository;
import com.SaaS.Constructora.projects.infrastructure.TaskStatus;
import com.SaaS.Constructora.projects.infrastructure.TaskStatusRepository;
import com.SaaS.Constructora.projects.interfaces.StatsResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StatsServiceTest {

    private final ProjectRepository projectRepository = mock(ProjectRepository.class);
    private final ProjectStageRepository stageRepository = mock(ProjectStageRepository.class);
    private final TaskRepository taskRepository = mock(TaskRepository.class);
    private final TaskStatusRepository statusRepository = mock(TaskStatusRepository.class);
    private final ProjectService projectService = mock(ProjectService.class);
    private final StatsService service = new StatsService(
            projectRepository, stageRepository, taskRepository, statusRepository, projectService);

    private final UUID tenantId = UUID.randomUUID();
    private UUID projectId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @Test
    void resumeLasTareasVisiblesDelTenantSinFiltrarLasEtapas() {
        Project project = new Project(tenantId, "Obra Norte", null, null);
        projectId = project.getId();
        ProjectStage stage = new ProjectStage(tenantId, projectId, "Construcción", 5);
        TaskStatus pending = new TaskStatus(tenantId, projectId, "Pendiente", "#EF4444", 1, true);
        TaskStatus done = new TaskStatus(tenantId, projectId, "Terminado", "#22C55E", 3, false, true);

        Task finished = new Task(tenantId, projectId, userId, "Cerrada", null,
                null, null, done.getId(), null, null, null, stage.getId());
        Task late = new Task(tenantId, projectId, userId, "Atrasada", null,
                LocalDate.now().minusDays(1), null, pending.getId(), null, null, null, stage.getId());
        Task withoutStage = new Task(tenantId, projectId, userId, "Sin etapa", null,
                pending.getId(), null, null, null);

        when(projectService.listVisibleProjectIds(tenantId, userId, Role.ADMIN))
                .thenReturn(List.of(projectId));
        when(projectRepository.findByTenantIdAndIdIn(tenantId, List.of(projectId)))
                .thenReturn(List.of(project));
        when(stageRepository.findByTenantIdAndProjectIdInOrderByStageOrderAsc(tenantId, List.of(projectId)))
                .thenReturn(List.of(stage));
        when(statusRepository.findByTenantIdAndProjectIdInOrderByStatusOrderAsc(tenantId, List.of(projectId)))
                .thenReturn(List.of(pending, done));
        when(taskRepository.findByTenantIdAndProjectIdIn(tenantId, List.of(projectId)))
                .thenReturn(List.of(finished, late, withoutStage));

        StatsResponse response = service.get(tenantId, userId, Role.ADMIN, null);

        assertEquals(tenantId, response.companyId());
        assertEquals(3, response.summary().totalTasks());
        assertEquals(1, response.summary().completedTasks());
        assertEquals(1, response.summary().lateTasks());
        assertEquals(1, response.summary().tasksWithoutStage());
        assertEquals(33.33, response.summary().completionRate());
        assertEquals(2, response.tasksByStage().size());
        assertEquals(2L, response.tasksByStage().getFirst().value());
        assertEquals("Sin etapa", response.tasksByStage().getLast().label());
        assertEquals(1L, response.tasksByStage().getLast().value());
        assertEquals(2, response.tasksByStatus().size());
        assertEquals(1, response.projectProgress().size());
        assertEquals(33.33, response.projectProgress().getFirst().progressPercent());
        verify(projectService).listVisibleProjectIds(tenantId, userId, Role.ADMIN);
    }

    @Test
    void unProyectoNoAccesibleSeReportaComoInexistente() {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"))
                .when(projectService)
                .ensureUserCanAccessProject(eq(projectId), eq(tenantId), eq(userId), eq(Role.MEMBER));

        assertThrows(ResponseStatusException.class,
                () -> service.get(tenantId, userId, Role.MEMBER, projectId));
    }

    @Test
    void sinProyectosVisiblesDevuelveUnResumenVacio() {
        when(projectService.listVisibleProjectIds(tenantId, userId, Role.MEMBER))
                .thenReturn(List.of());

        StatsResponse response = service.get(tenantId, userId, Role.MEMBER, null);

        assertEquals(0, response.summary().totalProjects());
        assertEquals(0, response.summary().totalTasks());
        assertEquals(List.of(), response.tasksByStage());
    }
}
