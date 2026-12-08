package com.SaaS.Constructora.identity.interfaces.dto;

import com.SaaS.Constructora.identity.application.UserTenant;
import java.util.UUID;

public record TenantOptionResponse(UUID tenantId, String name, String slug, String role) {
    public static TenantOptionResponse from(UserTenant t) {
        return new TenantOptionResponse(t.tenantId(), t.name(), t.slug(), t.role());
    }
}
