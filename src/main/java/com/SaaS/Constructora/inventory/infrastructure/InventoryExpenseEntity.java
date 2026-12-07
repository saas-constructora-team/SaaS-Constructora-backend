package com.SaaS.Constructora.inventory.infrastructure;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "inventory_expenses")
public class InventoryExpenseEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(length = 120)
    private String category;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "idempotency_key", length = 120)
    private String idempotencyKey;

    protected InventoryExpenseEntity() { }

    public InventoryExpenseEntity(UUID id, UUID tenantId, UUID projectId, String description,
                                  BigDecimal amount, LocalDate date, String category, String notes,
                                  UUID createdBy, Instant createdAt, String idempotencyKey) {
        this.id = id;
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.description = description;
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.notes = notes;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.idempotencyKey = idempotencyKey;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProjectId() { return projectId; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getDate() { return date; }
    public String getCategory() { return category; }
    public String getNotes() { return notes; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public String getIdempotencyKey() { return idempotencyKey; }
}
