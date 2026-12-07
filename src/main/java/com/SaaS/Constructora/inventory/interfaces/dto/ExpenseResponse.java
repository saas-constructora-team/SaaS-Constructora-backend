package com.SaaS.Constructora.inventory.interfaces.dto;

import com.SaaS.Constructora.inventory.infrastructure.InventoryExpenseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ExpenseResponse(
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
    public static ExpenseResponse from(InventoryExpenseEntity e) {
        return new ExpenseResponse(e.getId(), e.getProjectId(), e.getDescription(), e.getAmount(),
                e.getDate(), e.getCategory(), e.getNotes(), e.getCreatedBy(), e.getCreatedAt());
    }
}
