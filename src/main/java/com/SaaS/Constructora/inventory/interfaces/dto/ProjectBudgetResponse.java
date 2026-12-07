package com.SaaS.Constructora.inventory.interfaces.dto;

import java.math.BigDecimal;

public record ProjectBudgetResponse(
        BigDecimal approvedBudget,
        String currency
) { }
