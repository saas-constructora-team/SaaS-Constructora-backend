package com.SaaS.Constructora.inventory.interfaces.dto;

import java.math.BigDecimal;

public record InventorySummaryResponse(
        BigDecimal approvedBudget,
        BigDecimal purchaseExpenses,
        BigDecimal otherExpenses,
        BigDecimal totalExpenses,
        BigDecimal totalIncome,
        BigDecimal availableBudget,
        String currency,
        long totalMaterials,
        long lowStockMaterials
) { }
