package com.SaaS.Constructora.projects.interfaces;

import com.SaaS.Constructora.documents.application.ports.FileUpload;
import com.SaaS.Constructora.projects.application.TaskAttachmentService;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/attachments")
public class TaskAttachmentController {

    private final TaskAttachmentService service;

    TaskAttachmentController(TaskAttachmentService service) { this.service = service; }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<TaskAttachmentResponse> upload(
            @CurrentUser AuthenticatedUser user,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.upload(user.tenantId(), projectId, taskId, user.userId(), user.role(), toFileUpload(file)));
    }

    @GetMapping
    List<TaskAttachmentResponse> list(@CurrentUser AuthenticatedUser user,
                                      @PathVariable UUID projectId,
                                      @PathVariable UUID taskId) {
        return service.list(user.tenantId(), projectId, taskId, user.userId(), user.role());
    }

    @GetMapping("/{attachmentId}/download")
    ResponseEntity<Void> download(@CurrentUser AuthenticatedUser user,
                                  @PathVariable UUID projectId,
                                  @PathVariable UUID taskId,
                                  @PathVariable UUID attachmentId) {
        String url = service.downloadUrl(user.tenantId(), projectId, taskId, attachmentId, user.userId(), user.role());
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, url).build();
    }

    private FileUpload toFileUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }
        try {
            return new FileUpload(file.getInputStream(), file.getOriginalFilename(), file.getContentType(), file.getSize());
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo", exception);
        }
    }
}
