package com.SaaS.Constructora.projects;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mide el percentil 95 de {@code PATCH /api/tasks/{id}/status} con 1000 tareas
 * en un proyecto (Requisito 8.3: p95 menor a 300 ms).
 *
 * <p>Depende del hardware, por eso está etiquetada {@code performance} y se
 * excluye de la ejecución por defecto. Para correrla (requiere Docker):
 * {@code ./mvnw test -Pperf -Dtest=TaskStatusPerformanceTest}</p>
 */
@Tag("performance")
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TaskStatusPerformanceTest {

    private static final int TASKS = 1000;
    private static final int WARM_UP = 50;
    private static final int MEASURED = 200;
    private static final long P95_LIMIT_MS = 300;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void patchStatusP95EsMenorA300msConMilTareas() throws Exception {
        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@demo.com\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(login, "$.accessToken");
        UUID userId = UUID.fromString(JsonPath.read(login, "$.user.id"));
        UUID tenantId = UUID.fromString(JsonPath.read(login, "$.user.tenantId"));

        String project = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Perf " + UUID.randomUUID() + "\","
                                + "\"clientName\":\"Cliente\",\"location\":\"Tuluá\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID projectId = UUID.fromString(JsonPath.read(project, "$.id"));

        String stages = mockMvc.perform(get("/api/projects/{id}/stages", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID stageId = UUID.fromString(JsonPath.read(stages, "$[0].id"));

        String statuses = mockMvc.perform(get("/api/projects/{id}/task-statuses", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID pending = UUID.fromString(JsonPath.read(statuses, "$[0].id"));
        UUID inProgress = UUID.fromString(JsonPath.read(statuses, "$[1].id"));

        jdbc.update("INSERT INTO tasks (id, tenant_id, project_id, title, status_id, created_by, stage_id) "
                + "SELECT gen_random_uuid(), ?, ?, 'Tarea ' || g, ?, ?, ? FROM generate_series(1, ?) g",
                tenantId, projectId, pending, userId, stageId, TASKS);
        List<UUID> taskIds = jdbc.queryForList(
                "SELECT id FROM tasks WHERE project_id = ?", UUID.class, projectId);

        long[] samples = new long[MEASURED];
        for (int i = 0; i < WARM_UP + MEASURED; i++) {
            UUID taskId = taskIds.get(i % taskIds.size());
            // Alterna el destino para que cada llamada escriba de verdad.
            UUID target = (i / taskIds.size()) % 2 == 0 ? inProgress : pending;
            long start = System.nanoTime();
            mockMvc.perform(patch("/api/tasks/{taskId}/status", taskId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"statusId\":\"" + target + "\"}"))
                    .andExpect(status().isOk());
            long elapsedNs = System.nanoTime() - start;
            if (i >= WARM_UP) {
                samples[i - WARM_UP] = elapsedNs;
            }
        }
        Arrays.sort(samples);
        long p95Ms = samples[(int) Math.ceil(0.95 * MEASURED) - 1] / 1_000_000;
        System.out.println("PATCH /status p95 = " + p95Ms + " ms (max "
                + samples[MEASURED - 1] / 1_000_000 + " ms, " + MEASURED + " muestras, "
                + TASKS + " tareas)");
        assertTrue(p95Ms < P95_LIMIT_MS, "p95 = " + p95Ms + " ms, límite " + P95_LIMIT_MS + " ms");
    }
}
