package com.SaaS.Constructora.realtime.infrastructure;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.application.ports.ProjectTenantPort;
import com.SaaS.Constructora.realtime.application.CachedRealtimeAccessPolicy;
import com.SaaS.Constructora.realtime.application.RealtimeAccessPolicy;
import com.SaaS.Constructora.shared.events.ProjectChanged;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

/** El canal SSE solo entrega avisos a los suscriptores autorizados del tenant. */
class RealtimeSubscriptionRegistryTest {

    /** Política simple: solo ven los usuarios de la lista. */
    private final Set<UUID> allowedUsers = new HashSet<>();
    private final RealtimeAccessPolicy policy = new RealtimeAccessPolicy() {
        @Override
        public boolean canView(UUID tenantId, UUID userId, Role role, UUID projectId) {
            return allowedUsers.contains(userId);
        }

        @Override
        public void invalidateUser(UUID tenantId, UUID userId) {
        }
    };
    private final RealtimeSubscriptionRegistry registry = new RealtimeSubscriptionRegistry(policy);
    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();

    @Test
    void publicaSoloAlSuscriptorDelMismoProyectoYTenant() throws Exception {
        allowedUsers.add(userId);
        SseEmitter sameProject = mock(SseEmitter.class);
        SseEmitter otherProject = mock(SseEmitter.class);
        SseEmitter otherTenant = mock(SseEmitter.class);
        registry.subscribe(tenantId, projectId, userId, Role.ADMIN, sameProject);
        registry.subscribe(tenantId, UUID.randomUUID(), userId, Role.ADMIN, otherProject);
        registry.subscribe(UUID.randomUUID(), projectId, userId, Role.ADMIN, otherTenant);
        clearInvocations(sameProject, otherProject, otherTenant);

        registry.publish(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.PROGRESS, projectId, UUID.randomUUID()));

        verify(sameProject).send(any(SseEmitter.SseEventBuilder.class));
        verify(otherProject, never()).send(any(SseEmitter.SseEventBuilder.class));
        verify(otherTenant, never()).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void elSuscriptorDeTodoElTenantRecibeCualquierProyecto() throws Exception {
        allowedUsers.add(userId);
        SseEmitter tenantWide = mock(SseEmitter.class);
        registry.subscribe(tenantId, null, userId, Role.ADMIN, tenantWide);
        clearInvocations(tenantWide);

        registry.publish(ProjectChanged.of(tenantId, UUID.randomUUID(),
                ProjectChanged.SITE_LOG, UUID.randomUUID(), UUID.randomUUID()));

        verify(tenantWide).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void elStreamTieneTimeoutFinitoParaNoRetenerConexiones() {
        SseEmitter emitter = registry.subscribe(tenantId, null, userId, Role.ADMIN);
        try {
            assertEquals(60_000L, emitter.getTimeout());
        } finally {
            emitter.complete();
        }
    }

    @Test
    void noEntregaAvisosAQuienNoTieneAccesoAlProyecto() throws Exception {
        SseEmitter denied = mock(SseEmitter.class);
        registry.subscribe(tenantId, null, userId, Role.ADMIN, denied);
        clearInvocations(denied);

        registry.publish(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.TASK, UUID.randomUUID(), UUID.randomUUID()));

        verify(denied, never()).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void sinInvalidarElCacheElAccesoRevocadoSigueSiendoElDelCacheYTrasInvalidarDejaDeRecibir() throws Exception {
        ProjectTenantPort projects = mock(ProjectTenantPort.class);
        CachedRealtimeAccessPolicy cached = new CachedRealtimeAccessPolicy(projects);
        RealtimeSubscriptionRegistry realRegistry = new RealtimeSubscriptionRegistry(cached);
        Role member = nonAdminRole();
        when(projects.isUserAssignedToProject(projectId, tenantId, userId)).thenReturn(true, false);
        SseEmitter emitter = mock(SseEmitter.class);
        realRegistry.subscribe(tenantId, projectId, userId, member, emitter);
        clearInvocations(emitter);
        ProjectChanged event = ProjectChanged.of(tenantId, projectId,
                ProjectChanged.TASK, UUID.randomUUID(), UUID.randomUUID());

        realRegistry.publish(event);
        verify(emitter, times(1)).send(any(SseEmitter.SseEventBuilder.class));

        // Acceso revocado: mientras el caché vive, aún se usa el valor anterior.
        realRegistry.publish(event);
        verify(emitter, times(2)).send(any(SseEmitter.SseEventBuilder.class));

        cached.invalidateUser(tenantId, userId);
        realRegistry.publish(event);
        verify(emitter, times(2)).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void conPoliticaRealNoEntregaAUnMiembroSinAsignacion() throws Exception {
        ProjectTenantPort projects = mock(ProjectTenantPort.class);
        when(projects.isUserAssignedToProject(projectId, tenantId, userId)).thenReturn(false);
        RealtimeSubscriptionRegistry realRegistry =
                new RealtimeSubscriptionRegistry(new CachedRealtimeAccessPolicy(projects));
        SseEmitter emitter = mock(SseEmitter.class);
        realRegistry.subscribe(tenantId, null, userId, nonAdminRole(), emitter);
        clearInvocations(emitter);

        realRegistry.publish(ProjectChanged.of(tenantId, projectId,
                ProjectChanged.TASK, UUID.randomUUID(), UUID.randomUUID()));

        verify(emitter, never()).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void elAvisoQueSeEnviaSoloLlevaMetadatosSinContenidoDeLaTarea() throws Exception {
        allowedUsers.add(userId);
        List<Object> sent = new ArrayList<>();
        SseEmitter emitter = new SseEmitter(60_000L) {
            @Override
            public synchronized void send(SseEventBuilder builder) {
                builder.build().forEach(item -> sent.add(item.getData()));
            }
        };
        registry.subscribe(tenantId, projectId, userId, Role.ADMIN, emitter);
        sent.clear();
        UUID taskId = UUID.randomUUID();
        ProjectChanged event = ProjectChanged.of(tenantId, projectId,
                ProjectChanged.TASK, taskId, UUID.randomUUID());

        registry.publish(event);

        assertTrue(sent.contains(event), "el payload debe ser el ProjectChanged tal cual");
        Set<String> fields = Arrays.stream(ProjectChanged.class.getRecordComponents())
                .map(RecordComponent::getName).collect(Collectors.toSet());
        assertEquals(Set.of("eventId", "tenantId", "projectId", "section", "entityId",
                "actorUserId", "occurredAt"), fields);
    }

    private static Role nonAdminRole() {
        return Arrays.stream(Role.values()).filter(r -> !r.canViewAllProjects())
                .findFirst().orElseThrow();
    }
}
