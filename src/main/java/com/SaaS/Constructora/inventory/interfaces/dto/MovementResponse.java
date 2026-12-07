package com.SaaS.Constructora.inventory.interfaces.dto;

import com.SaaS.Constructora.inventory.domain.InventoryMovementType;
import com.SaaS.Constructora.inventory.infrastructure.InventoryMovementEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovementResponse(
        UUID id,
        UUID materialId,
        InventoryMovementType type,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal total,
        UUID responsibleUserId,
        Instant occurredAt,
        UUID purchaseId,
        UUID consumptionId,
        String notes
) {
    public static MovementResponse from(InventoryMovementEntity e) {
        return new MovementResponse(e.getId(), e.getMaterialId(), e.getType(), e.getQuantity(), e.getUnitPrice(),
                e.getTotal(), e.getResponsibleUserId(), e.getOccurredAt(), e.getPurchaseId(), e.getConsumptionId(), e.getNotes());
    }
}
