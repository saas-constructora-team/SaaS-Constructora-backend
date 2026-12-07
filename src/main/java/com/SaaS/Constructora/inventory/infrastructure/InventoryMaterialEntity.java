package com.SaaS.Constructora.inventory.infrastructure;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_materials")
public class InventoryMaterialEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(length = 120)
    private String category;

    @Column(nullable = false, length = 50)
    private String unit;

    @Column(name = "available_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal availableQuantity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected InventoryMaterialEntity() { }

    public InventoryMaterialEntity(UUID id, UUID tenantId, UUID projectId, String name, String description,
                                   String category, String unit, BigDecimal availableQuantity, Instant now) {
        this.id = id;
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.name = name;
        this.description = description;
        this.category = category;
        this.unit = unit;
        this.availableQuantity = availableQuantity;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void addStock(BigDecimal quantity, Instant now) {
        this.availableQuantity = this.availableQuantity.add(quantity);
        this.updatedAt = now;
    }

    public void removeStock(BigDecimal quantity, Instant now) {
        this.availableQuantity = this.availableQuantity.subtract(quantity);
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProjectId() { return projectId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getUnit() { return unit; }
    public BigDecimal getAvailableQuantity() { return availableQuantity; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
