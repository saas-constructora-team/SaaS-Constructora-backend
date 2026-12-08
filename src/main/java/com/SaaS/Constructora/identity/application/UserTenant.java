package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Tenant;

import java.util.UUID;

/** Tenant visible para un usuario autenticado, con su rol activo en esa empresa. */
public record UserTenant(UUID tenantId, String name, String slug, String role) {
    public static UserTenant from(Tenant tenant, Membership membership) {
        return new UserTenant(tenant.getId(), tenant.getName(), tenant.getSlug(),
                membership.getRole().name());
    }
}
