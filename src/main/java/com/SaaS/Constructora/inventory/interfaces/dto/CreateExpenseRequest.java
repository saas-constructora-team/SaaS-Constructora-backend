package com.SaaS.Constructora.inventory.interfaces.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateExpenseRequest(
        @NotBlank @Size(max = 200) String description,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull LocalDate date,
        @Size(max = 120) String category,
        @Size(max = 2000) String notes,
        @Size(max = 120) String idempotencyKey
) { }
