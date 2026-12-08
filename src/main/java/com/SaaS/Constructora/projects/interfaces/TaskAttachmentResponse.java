package com.SaaS.Constructora.projects.interfaces;

import com.SaaS.Constructora.projects.infrastructure.TaskAttachmentEntity;

import java.time.LocalDateTime;
import java.util.UUID;

public record TaskAttachmentResponse(
        UUID id,
        UUID taskId,
        String originalName,
        String contentType,
        long sizeBytes,
        String sha256,
        UUID uploadedBy,
        LocalDateTime createdAt
) {
    public static TaskAttachmentResponse from(TaskAttachmentEntity e) {
        return new TaskAttachmentResponse(e.getId(), e.getTaskId(), e.getOriginalName(),
                e.getContentType(), e.getSizeBytes(), e.getSha256(), e.getUploadedBy(), e.getCreatedAt());
    }
}
