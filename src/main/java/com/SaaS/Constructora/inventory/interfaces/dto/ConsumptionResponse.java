package com.SaaS.Constructora.inventory.interfaces.dto;

import com.SaaS.Constructora.inventory.infrastructure.InventoryConsumptionEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ConsumptionResponse(
        UUID id,
        UUID materialId,
        BigDecimal quantity,
        String reason,
        UUID stageId,
        UUID taskId,
        UUID createdBy,
        Instant createdAt
) {
    public static ConsumptionResponse from(InventoryConsumptionEntity e) {
        return new ConsumptionResponse(e.getId(), e.getMaterialId(), e.getQuantity(), e.getReason(),
                e.getStageId(), e.getTaskId(), e.getCreatedBy(), e.getCreatedAt());
    }
}
