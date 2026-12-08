package com.SaaS.Constructora.projects.interfaces;

import com.SaaS.Constructora.inventory.application.InventoryService;
import com.SaaS.Constructora.inventory.interfaces.dto.AddConsumptionRequest;
import com.SaaS.Constructora.inventory.interfaces.dto.ConsumptionResultResponse;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Registra consumo de material asociado a una tarea (descuenta stock y contabiliza movimiento). */
@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/materials")
public class TaskMaterialController {

    private final InventoryService inventoryService;

    TaskMaterialController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/{materialId}/consumptions")
    ResponseEntity<ConsumptionResultResponse> addConsumption(
            @CurrentUser AuthenticatedUser user,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @PathVariable UUID materialId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody AddConsumptionRequest request) {
        AddConsumptionRequest linked = new AddConsumptionRequest(
                request.quantity(), request.reason(), request.stageId(), taskId, request.idempotencyKey());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventoryService.addConsumption(user.tenantId(), projectId, materialId, user.userId(), user.role(), linked, idempotencyKey));
    }
}
