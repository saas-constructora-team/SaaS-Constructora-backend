package com.SaaS.Constructora.inventory.infrastructure;

import com.SaaS.Constructora.inventory.domain.InventoryPurchaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface InventoryPurchaseJpaRepository extends JpaRepository<InventoryPurchaseEntity, UUID> {

    Optional<InventoryPurchaseEntity> findByIdAndTenantIdAndProjectId(UUID id, UUID tenantId, UUID projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from InventoryPurchaseEntity p where p.id = :id and p.tenantId = :tenantId and p.projectId = :projectId")
    Optional<InventoryPurchaseEntity> findByIdAndTenantIdAndProjectIdForUpdate(
            @Param("id") UUID id, @Param("tenantId") UUID tenantId, @Param("projectId") UUID projectId);

    Optional<InventoryPurchaseEntity> findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(
            UUID tenantId, UUID projectId, UUID createdBy, String idempotencyKey);

    @Query("select coalesce(sum(p.total), 0) from InventoryPurchaseEntity p where p.tenantId=:tenantId and p.projectId=:projectId and p.status=:status")
    BigDecimal sumTotalByTenantIdAndProjectIdAndStatus(
            @Param("tenantId") UUID tenantId, @Param("projectId") UUID projectId, @Param("status") InventoryPurchaseStatus status);
}
