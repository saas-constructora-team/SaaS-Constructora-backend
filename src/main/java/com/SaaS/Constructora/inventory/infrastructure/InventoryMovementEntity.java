package com.SaaS.Constructora.inventory.infrastructure;

import com.SaaS.Constructora.inventory.domain.InventoryMovementType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovementEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "material_id", nullable = false, updatable = false)
    private UUID materialId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InventoryMovementType type;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_price", precision = 19, scale = 2)
    private BigDecimal unitPrice;

    @Column(precision = 19, scale = 2)
    private BigDecimal total;

    @Column(name = "responsible_user_id", nullable = false, updatable = false)
    private UUID responsibleUserId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "purchase_id")
    private UUID purchaseId;

    @Column(name = "consumption_id")
    private UUID consumptionId;

    @Column(length = 2000)
    private String notes;

    protected InventoryMovementEntity() { }

    public InventoryMovementEntity(UUID id, UUID tenantId, UUID projectId, UUID materialId,
                                   InventoryMovementType type, BigDecimal quantity, BigDecimal unitPrice,
                                   BigDecimal total, UUID responsibleUserId, Instant occurredAt,
                                   UUID purchaseId, UUID consumptionId, String notes) {
        this.id = id;
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.materialId = materialId;
        this.type = type;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.total = total;
        this.responsibleUserId = responsibleUserId;
        this.occurredAt = occurredAt;
        this.purchaseId = purchaseId;
        this.consumptionId = consumptionId;
        this.notes = notes;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProjectId() { return projectId; }
    public UUID getMaterialId() { return materialId; }
    public InventoryMovementType getType() { return type; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotal() { return total; }
    public UUID getResponsibleUserId() { return responsibleUserId; }
    public Instant getOccurredAt() { return occurredAt; }
    public UUID getPurchaseId() { return purchaseId; }
    public UUID getConsumptionId() { return consumptionId; }
    public String getNotes() { return notes; }
}
