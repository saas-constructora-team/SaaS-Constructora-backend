package com.SaaS.Constructora.inventory.interfaces.dto;

import com.SaaS.Constructora.inventory.infrastructure.InventoryIncomeEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record IncomeResponse(
        UUID id,
        UUID projectId,
        String description,
        BigDecimal amount,
        LocalDate date,
        String category,
        String notes,
        UUID createdBy,
        Instant createdAt
) {
    public static IncomeResponse from(InventoryIncomeEntity e) {
        return new IncomeResponse(e.getId(), e.getProjectId(), e.getDescription(), e.getAmount(),
                e.getDate(), e.getCategory(), e.getNotes(), e.getCreatedBy(), e.getCreatedAt());
    }
}
