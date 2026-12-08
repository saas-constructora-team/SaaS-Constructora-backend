package com.SaaS.Constructora.projects.application;

import com.SaaS.Constructora.documents.application.ports.FileUpload;
import com.SaaS.Constructora.documents.application.ports.ObjectStoragePort;
import com.SaaS.Constructora.identity.application.TaskCreationPermissionService;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.projects.infrastructure.Task;
import com.SaaS.Constructora.projects.infrastructure.TaskAttachmentEntity;
import com.SaaS.Constructora.projects.infrastructure.TaskAttachmentRepository;
import com.SaaS.Constructora.projects.infrastructure.TaskRepository;
import com.SaaS.Constructora.projects.interfaces.TaskAttachmentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Adjunta y descarga archivos de tareas en S3 (Neon Object Storage). */
@Service
public class TaskAttachmentService {

    private static final Logger log = LoggerFactory.getLogger(TaskAttachmentService.class);
    private static final long MAX_SIZE_BYTES = 50L * 1024 * 1024;

    private final TaskRepository tasks;
    private final TaskAttachmentRepository attachments;
    private final ProjectService projectService;
    private final TaskCreationPermissionService permissionService;
    private final ObjectStoragePort storage;

    public TaskAttachmentService(TaskRepository tasks, TaskAttachmentRepository attachments,
                                 ProjectService projectService,
                                 TaskCreationPermissionService permissionService,
                                 ObjectStoragePort storage) {
        this.tasks = tasks;
        this.attachments = attachments;
        this.projectService = projectService;
        this.permissionService = permissionService;
        this.storage = storage;
    }

    @Transactional
    public TaskAttachmentResponse upload(UUID tenantId, UUID projectId, UUID taskId,
                                         UUID userId, Role role, FileUpload file) {
        permissionService.requireCanCreateTasks(tenantId, userId);
        Task task = requireTask(tenantId, projectId, taskId);
        projectService.ensureUserCanAccessProject(task.getProjectId(), tenantId, userId, role);
        if (file == null || file.size() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }
        if (file.size() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo supera el tamaño máximo permitido");
        }

        UUID attachmentId = UUID.randomUUID();
        String name = safeFileName(file.originalName());
        String contentType = safeContentType(file.contentType());
        String key = "tenants/" + tenantId + "/projects/" + projectId + "/tasks/" + taskId
                + "/attachments/" + attachmentId + "/" + name;
        MessageDigest digest = sha256Digest();
        try (DigestInputStream content = new DigestInputStream(file.content(), digest)) {
            storage.store(key, content, file.size(), contentType);
            String sha256 = HexFormat.of().formatHex(digest.digest());
            TaskAttachmentEntity saved = attachments.save(new TaskAttachmentEntity(
                    attachmentId, tenantId, projectId, taskId, key, contentType,
                    file.size(), sha256, name, userId, LocalDateTime.now()));
            return TaskAttachmentResponse.from(saved);
        } catch (IOException exception) {
            compensate(key);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo", exception);
        } catch (RuntimeException exception) {
            compensate(key);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<TaskAttachmentResponse> list(UUID tenantId, UUID projectId, UUID taskId,
                                             UUID userId, Role role) {
        Task task = requireTask(tenantId, projectId, taskId);
        projectService.ensureUserCanAccessProject(task.getProjectId(), tenantId, userId, role);
        return attachments.findByTenantIdAndTaskIdOrderByCreatedAtDesc(tenantId, taskId)
                .stream().map(TaskAttachmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public String downloadUrl(UUID tenantId, UUID projectId, UUID taskId, UUID attachmentId,
                              UUID userId, Role role) {
        Task task = requireTask(tenantId, projectId, taskId);
        projectService.ensureUserCanAccessProject(task.getProjectId(), tenantId, userId, role);
        TaskAttachmentEntity attachment = attachments.findByIdAndTenantIdAndTaskId(attachmentId, tenantId, taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Adjunto no encontrado"));
        return storage.presignDownload(attachment.getObjectKey(), attachment.getOriginalName());
    }

    private Task requireTask(UUID tenantId, UUID projectId, UUID taskId) {
        Task task = tasks.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));
        if (!task.getProjectId().equals(projectId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada");
        }
        return task;
    }

    private void compensate(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException exception) {
            log.warn("No se pudo compensar el objeto {} tras un fallo", key, exception);
        }
    }

    private MessageDigest sha256Digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no disponible", exception);
        }
    }

    private String safeContentType(String contentType) {
        return (contentType == null || contentType.isBlank())
                ? "application/octet-stream" : contentType.trim();
    }

    private String safeFileName(String originalName) {
        String base = originalName == null ? "archivo" : originalName;
        String normalized = Normalizer.normalize(base, Normalizer.Form.NFKC)
                .replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (normalized.isBlank()) normalized = "archivo";
        if (normalized.length() > 120) {
            String ext = "";
            int dot = normalized.lastIndexOf('.');
            if (dot > 0 && dot < normalized.length() - 1) ext = normalized.substring(dot);
            String stem = normalized.substring(0, Math.max(1, 120 - ext.length()));
            normalized = stem + ext;
        }
        return normalized.toLowerCase(Locale.ROOT);
    }
}
