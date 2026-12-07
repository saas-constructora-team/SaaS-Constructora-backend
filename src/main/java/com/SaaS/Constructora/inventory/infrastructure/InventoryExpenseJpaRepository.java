package com.SaaS.Constructora.inventory.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface InventoryExpenseJpaRepository extends JpaRepository<InventoryExpenseEntity, UUID> {

    Page<InventoryExpenseEntity> findByTenantIdAndProjectId(UUID tenantId, UUID projectId, Pageable pageable);

    Optional<InventoryExpenseEntity> findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(
            UUID tenantId, UUID projectId, UUID createdBy, String idempotencyKey);

    @Query("select coalesce(sum(e.amount), 0) from InventoryExpenseEntity e where e.tenantId = :tenantId and e.projectId = :projectId")
    BigDecimal sumAmountByTenantIdAndProjectId(@Param("tenantId") UUID tenantId, @Param("projectId") UUID projectId);
}
