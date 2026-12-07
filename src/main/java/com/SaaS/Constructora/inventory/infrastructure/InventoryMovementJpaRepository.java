package com.SaaS.Constructora.inventory.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InventoryMovementJpaRepository extends JpaRepository<InventoryMovementEntity, UUID> {
    Page<InventoryMovementEntity> findByTenantIdAndProjectId(UUID tenantId, UUID projectId, Pageable pageable);
}
