package com.SaaS.Constructora.inventory.interfaces.dto;

import com.SaaS.Constructora.inventory.domain.InventoryPurchaseStatus;
import com.SaaS.Constructora.inventory.infrastructure.InventoryPurchaseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PurchaseResponse(
        UUID id,
        UUID materialId,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal total,
        LocalDate purchaseDate,
        String notes,
        UUID createdBy,
        Instant createdAt,
        InventoryPurchaseStatus status
) {
    public static PurchaseResponse from(InventoryPurchaseEntity e) {
        return new PurchaseResponse(e.getId(), e.getMaterialId(), e.getQuantity(), e.getUnitPrice(),
                e.getTotal(), e.getPurchaseDate(), e.getNotes(), e.getCreatedBy(), e.getCreatedAt(), e.getStatus());
    }
}
