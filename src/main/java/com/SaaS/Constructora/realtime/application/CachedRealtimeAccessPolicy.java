package com.SaaS.Constructora.realtime.application;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.application.ports.ProjectTenantPort;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Implementación sobre {@link ProjectTenantPort#isUserAssignedToProject} con un
 * caché de 30 s por (tenantId, userId, projectId). Los roles que ven todos los
 * proyectos pasan sin consulta.
 */
@Component
public class CachedRealtimeAccessPolicy implements RealtimeAccessPolicy {

    static final Duration TTL = Duration.ofSeconds(30);

    private record Key(UUID tenantId, UUID userId, UUID projectId) {}

    private record Entry(boolean allowed, long expiresAtNanos) {}

    private final ProjectTenantPort projects;
    private final Clock clock;
    private final Map<Key, Entry> cache = new ConcurrentHashMap<>();

    @Autowired
    public CachedRealtimeAccessPolicy(ProjectTenantPort projects) {
        this(projects, Clock.systemUTC());
    }

    CachedRealtimeAccessPolicy(ProjectTenantPort projects, Clock clock) {
        this.projects = projects;
        this.clock = clock;
    }

    @Override
    public boolean canView(UUID tenantId, UUID userId, Role role, UUID projectId) {
        if (role != null && role.canViewAllProjects()) {
            return true;
        }
        long now = nowNanos();
        Key key = new Key(tenantId, userId, projectId);
        Entry cached = cache.get(key);
        if (cached != null && now < cached.expiresAtNanos()) {
            return cached.allowed();
        }
        boolean allowed = projects.isUserAssignedToProject(projectId, tenantId, userId);
        cache.put(key, new Entry(allowed, now + TTL.toNanos()));
        return allowed;
    }

    @Override
    public void invalidateUser(UUID tenantId, UUID userId) {
        cache.keySet().removeIf(k -> k.tenantId().equals(tenantId) && k.userId().equals(userId));
    }

    private long nowNanos() {
        return Duration.between(java.time.Instant.EPOCH, clock.instant()).toNanos();
    }
}
