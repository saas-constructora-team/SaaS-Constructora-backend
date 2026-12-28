package com.SaaS.Constructora.projects;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.application.TaskService;
import com.SaaS.Constructora.projects.interfaces.CreateTaskRequest;
import com.SaaS.Constructora.projects.interfaces.TaskResponse;
import com.SaaS.Constructora.shared.events.ProjectChanged;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Entrega de {@link ProjectChanged}(TASK) tras el commit con un listener real
 * {@link ApplicationModuleListener}: se entrega con los metadatos correctos y
 * no se entrega si la transacción se revierte.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Import(TaskChangedEventDeliveryIntegrationTest.RecorderConfig.class)
class TaskChangedEventDeliveryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    static class Recorder {
        private final List<ProjectChanged> events = new CopyOnWriteArrayList<>();

        List<ProjectChanged> events() {
            return events;
        }

        @ApplicationModuleListener
        void on(ProjectChanged event) {
            events.add(event);
        }
    }

    @TestConfiguration
    static class RecorderConfig {
        @Bean
        Recorder taskEventRecorder() {
            return new Recorder();
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private TaskService taskService;
    @Autowired private TransactionTemplate tx;
    @Autowired private Recorder recorder;

    private String token;
    private UUID tenantId;
    private UUID userId;
    private UUID projectId;
    private UUID stageId;
    private String inProgressStatusId;

    @BeforeEach
    void setUp() throws Exception {
        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@demo.com\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        token = JsonPath.read(login, "$.accessToken");
        userId = UUID.fromString(JsonPath.read(login, "$.user.id"));
        tenantId = UUID.fromString(JsonPath.read(login, "$.user.tenantId"));
        String project = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Eventos " + UUID.randomUUID() + "\","
                                + "\"clientName\":\"Cliente\",\"location\":\"Tuluá\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        projectId = UUID.fromString(JsonPath.read(project, "$.id"));
        String stages = mockMvc.perform(get("/api/projects/{id}/stages", projectId)
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        stageId = UUID.fromString(JsonPath.read(stages, "$[0].id"));
        String statuses = mockMvc.perform(get("/api/projects/{id}/task-statuses", projectId)
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        inProgressStatusId = JsonPath.read(statuses, "$[1].id");
    }

    private TaskResponse createTask() {
        return taskService.create(tenantId, projectId, userId, Role.ADMIN,
                new CreateTaskRequest("Tarea", null, null, null, null, null, null, null, stageId));
    }

    private List<ProjectChanged> awaitTaskEvents(UUID entityId, int expected) throws Exception {
        for (int i = 0; i < 50; i++) {
            List<ProjectChanged> found = recorder.events().stream()
                    .filter(e -> ProjectChanged.TASK.equals(e.section()) && entityId.equals(e.entityId()))
                    .toList();
            if (found.size() >= expected) {
                return found;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("No llegaron " + expected + " avisos TASK para " + entityId);
    }

    @Test
    void cadaOperacionEntregaUnAvisoTaskDespuesDelCommit() throws Exception {
        TaskResponse task = createTask();
        taskService.update(tenantId, task.id(), userId, Role.ADMIN,
                new CreateTaskRequest("Editada", null, null, null, null, null, null, null, stageId));
        taskService.changeStatus(tenantId, task.id(), userId, Role.ADMIN,
                UUID.fromString(inProgressStatusId));
        taskService.moveToStage(tenantId, task.id(), userId, Role.ADMIN, stageId);

        List<ProjectChanged> delivered = awaitTaskEvents(task.id(), 4);

        assertEquals(4, delivered.size());
        for (ProjectChanged event : delivered) {
            assertEquals(tenantId, event.tenantId());
            assertEquals(projectId, event.projectId());
            assertEquals(userId, event.actorUserId());
        }
    }

    @Test
    void noEntregaElAvisoSiLaTransaccionSeRevierte() throws Exception {
        TaskResponse task = createTask();
        awaitTaskEvents(task.id(), 1);
        int before = recorder.events().size();

        tx.executeWithoutResult(status -> {
            taskService.changeStatus(tenantId, task.id(), userId, Role.ADMIN,
                    UUID.fromString(inProgressStatusId));
            status.setRollbackOnly();
        });
        Thread.sleep(1000);

        assertEquals(before, recorder.events().size());
        assertTrue(recorder.events().stream().noneMatch(e -> e.entityId().equals(task.id())
                && recorder.events().indexOf(e) >= before));
    }
}
