package com.SaaS.Constructora.inventory.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryMaterialJpaRepository extends JpaRepository<InventoryMaterialEntity, UUID> {

    Optional<InventoryMaterialEntity> findByIdAndTenantIdAndProjectId(UUID id, UUID tenantId, UUID projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from InventoryMaterialEntity m where m.id = :id and m.tenantId = :tenantId and m.projectId = :projectId")
    Optional<InventoryMaterialEntity> findByIdAndTenantIdAndProjectIdForUpdate(
            @Param("id") UUID id, @Param("tenantId") UUID tenantId, @Param("projectId") UUID projectId);

    List<InventoryMaterialEntity> findByTenantIdAndProjectIdOrderByNameAsc(UUID tenantId, UUID projectId);

    long countByTenantIdAndProjectId(UUID tenantId, UUID projectId);

    long countByTenantIdAndProjectIdAndAvailableQuantityLessThanEqual(UUID tenantId, UUID projectId, java.math.BigDecimal quantity);

    boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);
}
