package com.SaaS.Constructora.inventory.interfaces.dto;

public record ConsumptionResultResponse(
        MaterialResponse material,
        ConsumptionResponse consumption,
        InventoryBudgetResponse budget
) { }
