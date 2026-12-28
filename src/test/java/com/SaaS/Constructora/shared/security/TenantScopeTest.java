package com.SaaS.Constructora.shared.security;

import com.SaaS.Constructora.identity.domain.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.Filter;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifica que {@link TenantScope#runAs} publique el tenant destino durante la
 * operación, reasigne el filtro Hibernate y restaure el contexto anterior al
 * terminar, incluso si la operación falla.
 */
class TenantScopeTest {

    private final EntityManagerFactory entityManagerFactory = mock(EntityManagerFactory.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final SessionFactory sessionFactory = mock(SessionFactory.class);
    private final Session session = mock(Session.class);
    private final Filter filter = mock(Filter.class);
    private final TenantScope tenantScope = new TenantScope(entityManager);

    @BeforeEach
    void configuraSesionHibernate() {
        when(entityManager.getEntityManagerFactory()).thenReturn(entityManagerFactory);
        when(entityManagerFactory.unwrap(SessionFactory.class)).thenReturn(sessionFactory);
        when(sessionFactory.getDefinedFilterNames()).thenReturn(Set.of(TenantScope.TENANT_FILTER));
        when(entityManager.unwrap(Session.class)).thenReturn(session);
        when(session.enableFilter(TenantScope.TENANT_FILTER)).thenReturn(filter);
        when(filter.setParameter(any(String.class), any())).thenReturn(filter);
    }

    @AfterEach
    void limpiaElContexto() {
        TenantContext.clear();
    }

    @Test
    void runAsPublicaElTenantDuranteLaOperacionYRestauraDespues() {
        UUID activeTenantId = UUID.randomUUID();
        UUID targetTenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(activeTenantId);
        TenantContext.setCurrentRole(Role.MEMBER);

        UUID resultado = tenantScope.runAs(targetTenantId, Role.ADMIN,
                () -> {
                    assertEquals(targetTenantId, TenantContext.getCurrentTenantId().orElseThrow());
                    assertEquals(Role.ADMIN, TenantContext.getCurrentRole().orElseThrow());
                    verify(filter).setParameter(TenantScope.TENANT_FILTER_PARAM, targetTenantId);
                    return TenantContext.getCurrentTenantId().orElseThrow();
                });

        assertEquals(targetTenantId, resultado);
        assertEquals(activeTenantId, TenantContext.getCurrentTenantId().orElseThrow());
        assertEquals(Role.MEMBER, TenantContext.getCurrentRole().orElseThrow());
        verify(filter).setParameter(TenantScope.TENANT_FILTER_PARAM, activeTenantId);
    }

    @Test
    void runAsRestauraElContextoAunqueLaOperacionFalle() {
        UUID activeTenantId = UUID.randomUUID();
        UUID targetTenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(activeTenantId);
        TenantContext.setCurrentRole(Role.MEMBER);

        assertThrows(IllegalStateException.class, () ->
                tenantScope.runAs(targetTenantId, Role.ADMIN, () -> {
                    throw new IllegalStateException("fallo simulado");
                }));

        assertEquals(activeTenantId, TenantContext.getCurrentTenantId().orElseThrow());
        assertEquals(Role.MEMBER, TenantContext.getCurrentRole().orElseThrow());
        verify(filter).setParameter(TenantScope.TENANT_FILTER_PARAM, activeTenantId);
    }

    @Test
    void runAsDesdeUnContextoVacioLoDejaVacioAlTerminar() {
        UUID targetTenantId = UUID.randomUUID();
        TenantContext.clear();

        String resultado = tenantScope.runAs(targetTenantId, Role.ADMIN, () -> "ok");

        assertEquals("ok", resultado);
        assertTrue(TenantContext.getCurrentTenantId().isEmpty());
        assertTrue(TenantContext.getCurrentRole().isEmpty());
        verify(session).disableFilter(TenantScope.TENANT_FILTER);
    }

    @Test
    void runAsDesdeUnContextoVacioYConFalloLoDejaVacio() {
        UUID targetTenantId = UUID.randomUUID();
        TenantContext.clear();

        assertThrows(IllegalStateException.class, () ->
                tenantScope.runAs(targetTenantId, Role.ADMIN, () -> {
                    throw new IllegalStateException("fallo simulado");
                }));

        assertTrue(TenantContext.getCurrentTenantId().isEmpty());
        assertTrue(TenantContext.getCurrentRole().isEmpty());
        verify(session).disableFilter(TenantScope.TENANT_FILTER);
    }

    @Test
    void bindPublicaElTenantYElRol() {
        UUID tenantId = UUID.randomUUID();

        tenantScope.bind(tenantId, Role.ADMIN);

        assertEquals(tenantId, TenantContext.getCurrentTenantId().orElseThrow());
        assertEquals(Role.ADMIN, TenantContext.getCurrentRole().orElseThrow());
        verify(filter).setParameter(TenantScope.TENANT_FILTER_PARAM, tenantId);
    }

    @Test
    void clearLimpiaElContextoYDeshabilitaElFiltro() {
        UUID tenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId);
        TenantContext.setCurrentRole(Role.ADMIN);

        tenantScope.clear();

        assertTrue(TenantContext.getCurrentTenantId().isEmpty());
        assertTrue(TenantContext.getCurrentRole().isEmpty());
        verify(session).disableFilter(TenantScope.TENANT_FILTER);
    }

    @Test
    void restoreSinTenantAnteriorLimpiaElContexto() {
        UUID tenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId);
        TenantContext.setCurrentRole(Role.ADMIN);

        tenantScope.restore(null, null);

        assertTrue(TenantContext.getCurrentTenantId().isEmpty());
        assertTrue(TenantContext.getCurrentRole().isEmpty());
        verify(session).disableFilter(TenantScope.TENANT_FILTER);
    }
}
