package com.SaaS.Constructora.identity.interfaces.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SwitchTenantRequest(@NotNull UUID tenantId) { }
