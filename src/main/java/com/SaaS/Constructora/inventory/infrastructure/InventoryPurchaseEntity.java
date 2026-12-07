package com.SaaS.Constructora.inventory.infrastructure;

import com.SaaS.Constructora.inventory.domain.InventoryPurchaseStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "inventory_purchases")
public class InventoryPurchaseEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "material_id", nullable = false, updatable = false)
    private UUID materialId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InventoryPurchaseStatus status;

    @Column(name = "reversal_reason", length = 2000)
    private String reversalReason;

    @Column(name = "reversed_by")
    private UUID reversedBy;

    @Column(name = "reversed_at")
    private Instant reversedAt;

    @Column(name = "idempotency_key", length = 120)
    private String idempotencyKey;

    protected InventoryPurchaseEntity() { }

    public InventoryPurchaseEntity(UUID id, UUID tenantId, UUID projectId, UUID materialId,
                                   BigDecimal quantity, BigDecimal unitPrice, BigDecimal total,
                                   LocalDate purchaseDate, String notes, UUID createdBy,
                                   Instant createdAt, String idempotencyKey) {
        this.id = id;
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.materialId = materialId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.total = total;
        this.purchaseDate = purchaseDate;
        this.notes = notes;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.status = InventoryPurchaseStatus.REGISTERED;
        this.idempotencyKey = idempotencyKey;
    }

    public void reverse(String reason, UUID userId, Instant at) {
        this.status = InventoryPurchaseStatus.REVERSED;
        this.reversalReason = reason;
        this.reversedBy = userId;
        this.reversedAt = at;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProjectId() { return projectId; }
    public UUID getMaterialId() { return materialId; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotal() { return total; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public String getNotes() { return notes; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public InventoryPurchaseStatus getStatus() { return status; }
    public String getReversalReason() { return reversalReason; }
    public UUID getReversedBy() { return reversedBy; }
    public Instant getReversedAt() { return reversedAt; }
    public String getIdempotencyKey() { return idempotencyKey; }
}
