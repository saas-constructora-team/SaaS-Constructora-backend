package com.SaaS.Constructora.identity.application.ports;

import com.SaaS.Constructora.identity.domain.Tenant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto (interfaz) para la persistencia de tenants; la implementación vive en infrastructure. */
public interface TenantRepository {
    boolean existsBySlug(String slug);

    /** Búsqueda por id (HU-01: la respuesta de login incluye el tenant del usuario). */
    Optional<Tenant> findById(UUID id);

    List<Tenant> findAllById(Collection<UUID> ids);

    Tenant save(Tenant tenant);
}
