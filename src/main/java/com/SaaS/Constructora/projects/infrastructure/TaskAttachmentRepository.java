package com.SaaS.Constructora.projects.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskAttachmentRepository extends JpaRepository<TaskAttachmentEntity, UUID> {
    List<TaskAttachmentEntity> findByTenantIdAndTaskIdOrderByCreatedAtDesc(UUID tenantId, UUID taskId);
    Optional<TaskAttachmentEntity> findByIdAndTenantIdAndTaskId(UUID id, UUID tenantId, UUID taskId);
}
