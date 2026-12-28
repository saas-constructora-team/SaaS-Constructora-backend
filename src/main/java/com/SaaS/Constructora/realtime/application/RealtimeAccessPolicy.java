package com.SaaS.Constructora.realtime.application;

import com.SaaS.Constructora.identity.domain.Role;
import java.util.UUID;

/**
 * Decide si una persona puede recibir avisos en tiempo real de un proyecto.
 * Funciona fuera de una petición HTTP: siempre recibe el tenantId explícito.
 */
public interface RealtimeAccessPolicy {

    boolean canView(UUID tenantId, UUID userId, Role role, UUID projectId);

    /** Descarta lo guardado de esa persona para que el próximo aviso consulte de nuevo. */
    void invalidateUser(UUID tenantId, UUID userId);
}
