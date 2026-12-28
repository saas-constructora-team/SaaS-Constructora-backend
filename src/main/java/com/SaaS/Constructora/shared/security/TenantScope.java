package com.SaaS.Constructora.shared.security;

import com.SaaS.Constructora.identity.domain.Role;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Ejecuta una operación bajo un tenant/rol concretos, reasignando el
 * {@link TenantContext} y el filtro Hibernate {@code tenantFilter}, y restaurando
 * el contexto anterior en {@code finally}.
 * <p>
 * Centraliza la manipulación del filtro Hibernate para que una creación en un
 * tenant distinto al del JWT no deje la sesión OSIV apuntando al tenant
 * equivocado, ni en caso de excepción.
 */
@Component
public final class TenantScope {

    /** Nombre del filtro Hibernate que aplica el aislamiento por tenant. */
    public static final String TENANT_FILTER = "tenantFilter";

    /** Parámetro con el que se alimenta el filtro Hibernate. */
    public static final String TENANT_FILTER_PARAM = "tenantId";

    private static final Logger log = LoggerFactory.getLogger(TenantScope.class);

    private final EntityManager entityManager;

    public TenantScope(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Ejecuta {@code work} con el tenant y rol indicados y restaura el contexto previo. */
    public <T> T runAs(UUID tenantId, Role role, Supplier<T> work) {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(work, "work");
        UUID previousTenantId = TenantContext.getCurrentTenantId().orElse(null);
        Role previousRole = TenantContext.getCurrentRole().orElse(null);
        try {
            bind(tenantId, role);
            return work.get();
        } finally {
            restore(previousTenantId, previousRole);
        }
    }

    /** Publica el tenant/rol vigente y habilita el filtro Hibernate sobre la sesión actual. */
    public void bind(UUID tenantId, Role role) {
        Objects.requireNonNull(tenantId, "tenantId");
        TenantContext.setCurrentTenantId(tenantId);
        if (role != null) {
            TenantContext.setCurrentRole(role);
        }
        enableTenantFilter(tenantId);
    }

    /** Restaura el tenant/rol previo (o limpia el contexto si no había ninguno). */
    public void restore(UUID tenantId, Role role) {
        if (tenantId == null) {
            disableTenantFilter();
            TenantContext.clear();
            return;
        }
        bind(tenantId, role);
    }

    /** Limpia el contexto y deshabilita el filtro; uso exclusivo al terminar la petición. */
    public void clear() {
        disableTenantFilter();
        TenantContext.clear();
    }

    private void enableTenantFilter(UUID tenantId) {
        SessionFactory sessionFactory = entityManager.getEntityManagerFactory()
                .unwrap(SessionFactory.class);
        if (!sessionFactory.getDefinedFilterNames().contains(TENANT_FILTER)) {
            return;
        }
        try {
            Session session = entityManager.unwrap(Session.class);
            session.enableFilter(TENANT_FILTER).setParameter(TENANT_FILTER_PARAM, tenantId);
        } catch (IllegalStateException ex) {
            log.debug("No hay una sesión Hibernate activa para habilitar {} en esta petición",
                    TENANT_FILTER);
        }
    }

    private void disableTenantFilter() {
        SessionFactory sessionFactory = entityManager.getEntityManagerFactory()
                .unwrap(SessionFactory.class);
        if (!sessionFactory.getDefinedFilterNames().contains(TENANT_FILTER)) {
            return;
        }
        try {
            entityManager.unwrap(Session.class).disableFilter(TENANT_FILTER);
        } catch (IllegalStateException ex) {
            log.debug("No hay una sesión Hibernate activa para deshabilitar {} en esta petición",
                    TENANT_FILTER);
        }
    }
}
