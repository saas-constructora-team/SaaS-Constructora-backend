package com.SaaS.Constructora.inventory.interfaces.dto;

import java.math.BigDecimal;

public record InventoryBudgetResponse(
        BigDecimal approvedBudget,
        BigDecimal inventoryExpenses,
        BigDecimal availableBudget,
        String currency
) { }
