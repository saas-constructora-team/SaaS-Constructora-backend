package com.SaaS.Constructora.inventory.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReversePurchaseRequest(
        @NotBlank @Size(max = 2000) String reason
) { }
