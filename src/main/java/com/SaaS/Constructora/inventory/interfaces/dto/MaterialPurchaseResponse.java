package com.SaaS.Constructora.inventory.interfaces.dto;

public record MaterialPurchaseResponse(
        MaterialResponse material,
        PurchaseResponse purchase,
        InventoryBudgetResponse budget
) { }
