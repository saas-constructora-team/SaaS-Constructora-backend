package com.SaaS.Constructora.inventory.interfaces.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record AddConsumptionRequest(
        @NotNull @DecimalMin(value = "0.0001") @Digits(integer = 15, fraction = 4) BigDecimal quantity,
        @NotBlank @Size(max = 2000) String reason,
        UUID stageId,
        UUID taskId,
        @Size(max = 120) String idempotencyKey
) {
    public AddConsumptionRequest(BigDecimal quantity, String reason, UUID stageId, String idempotencyKey) {
        this(quantity, reason, stageId, null, idempotencyKey);
    }
}
