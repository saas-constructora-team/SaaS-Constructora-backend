package com.SaaS.Constructora.inventory.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InventoryConsumptionJpaRepository extends JpaRepository<InventoryConsumptionEntity, UUID> {
    Optional<InventoryConsumptionEntity> findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(
            UUID tenantId, UUID projectId, UUID createdBy, String idempotencyKey);
}
