package com.SaaS.Constructora.inventory.infrastructure;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_consumptions")
public class InventoryConsumptionEntity {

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

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(name = "stage_id")
    private UUID stageId;

    @Column(name = "task_id")
    private UUID taskId;

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "idempotency_key", length = 120)
    private String idempotencyKey;

    protected InventoryConsumptionEntity() { }

    public InventoryConsumptionEntity(UUID id, UUID tenantId, UUID projectId, UUID materialId,
                                      BigDecimal quantity, String reason, UUID stageId,
                                      UUID createdBy, Instant createdAt, String idempotencyKey) {
        this(id, tenantId, projectId, materialId, quantity, reason, stageId, null, createdBy, createdAt, idempotencyKey);
    }

    public InventoryConsumptionEntity(UUID id, UUID tenantId, UUID projectId, UUID materialId,
                                      BigDecimal quantity, String reason, UUID stageId, UUID taskId,
                                      UUID createdBy, Instant createdAt, String idempotencyKey) {
        this.id = id;
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.materialId = materialId;
        this.quantity = quantity;
        this.reason = reason;
        this.stageId = stageId;
        this.taskId = taskId;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.idempotencyKey = idempotencyKey;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProjectId() { return projectId; }
    public UUID getMaterialId() { return materialId; }
    public BigDecimal getQuantity() { return quantity; }
    public String getReason() { return reason; }
    public UUID getStageId() { return stageId; }
    public UUID getTaskId() { return taskId; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public String getIdempotencyKey() { return idempotencyKey; }
}
