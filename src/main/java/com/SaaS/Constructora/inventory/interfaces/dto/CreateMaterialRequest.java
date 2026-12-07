package com.SaaS.Constructora.inventory.interfaces.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateMaterialRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String description,
        @Size(max = 120) String category,
        @NotBlank @Size(max = 50) String unit,
        @NotNull @DecimalMin(value = "0.0001", inclusive = true) @Digits(integer = 15, fraction = 4) BigDecimal quantity,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 17, fraction = 2) BigDecimal unitPrice,
        @NotNull LocalDate purchaseDate,
        @Size(max = 2000) String notes,
        @Size(max = 120) String idempotencyKey
) { }
