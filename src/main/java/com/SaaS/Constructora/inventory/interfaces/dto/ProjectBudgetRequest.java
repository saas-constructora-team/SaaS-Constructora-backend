package com.SaaS.Constructora.inventory.interfaces.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProjectBudgetRequest(
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 17, fraction = 2) BigDecimal approvedBudget,
        @Size(min = 3, max = 3) String currency
) { }
