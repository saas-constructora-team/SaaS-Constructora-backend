package com.SaaS.Constructora.inventory.interfaces.dto;

import com.SaaS.Constructora.inventory.infrastructure.InventoryMaterialEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MaterialResponse(
        UUID id,
        UUID projectId,
        String name,
        String description,
        String category,
        String unit,
        BigDecimal availableQuantity,
        Instant createdAt,
        Instant updatedAt
) {
    public static MaterialResponse from(InventoryMaterialEntity e) {
        return new MaterialResponse(e.getId(), e.getProjectId(), e.getName(), e.getDescription(),
                e.getCategory(), e.getUnit(), e.getAvailableQuantity(), e.getCreatedAt(), e.getUpdatedAt());
    }
}
