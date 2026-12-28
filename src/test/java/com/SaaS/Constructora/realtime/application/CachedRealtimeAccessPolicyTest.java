package com.SaaS.Constructora.realtime.application;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.application.ports.ProjectTenantPort;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CachedRealtimeAccessPolicyTest {

    private final ProjectTenantPort projects = mock(ProjectTenantPort.class);
    private final UUID tenant = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private final UUID project = UUID.randomUUID();

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2025-01-01T00:00:00Z");
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private static Role nonAdmin() {
        for (Role r : Role.values()) {
            if (!r.canViewAllProjects()) return r;
        }
        throw new IllegalStateException();
    }

    private static Role admin() {
        for (Role r : Role.values()) {
            if (r.canViewAllProjects()) return r;
        }
        throw new IllegalStateException();
    }

    @Test
    void adminPassesWithoutQuery() {
        var policy = new CachedRealtimeAccessPolicy(projects, new MutableClock());
        assertTrue(policy.canView(tenant, user, admin(), project));
        verify(projects, never()).isUserAssignedToProject(project, tenant, user);
    }

    @Test
    void cachesFor30SecondsAndPassesTenantExplicitly() {
        var clock = new MutableClock();
        var policy = new CachedRealtimeAccessPolicy(projects, clock);
        when(projects.isUserAssignedToProject(project, tenant, user)).thenReturn(true);

        assertTrue(policy.canView(tenant, user, nonAdmin(), project));
        assertTrue(policy.canView(tenant, user, nonAdmin(), project));
        verify(projects, times(1)).isUserAssignedToProject(project, tenant, user);

        clock.now = clock.now.plusSeconds(31);
        policy.canView(tenant, user, nonAdmin(), project);
        verify(projects, times(2)).isUserAssignedToProject(project, tenant, user);
    }

    @Test
    void invalidateUserForcesNewQueryOnlyForThatUser() {
        var policy = new CachedRealtimeAccessPolicy(projects, new MutableClock());
        UUID other = UUID.randomUUID();
        when(projects.isUserAssignedToProject(project, tenant, user)).thenReturn(true, false);
        when(projects.isUserAssignedToProject(project, tenant, other)).thenReturn(true);

        assertTrue(policy.canView(tenant, user, nonAdmin(), project));
        assertTrue(policy.canView(tenant, other, nonAdmin(), project));
        policy.invalidateUser(tenant, user);

        assertFalse(policy.canView(tenant, user, nonAdmin(), project));
        assertTrue(policy.canView(tenant, other, nonAdmin(), project));
        verify(projects, times(1)).isUserAssignedToProject(project, tenant, other);
    }
}
