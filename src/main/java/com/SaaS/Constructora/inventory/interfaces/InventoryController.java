package com.SaaS.Constructora.inventory.interfaces;

import com.SaaS.Constructora.inventory.application.InventoryService;
import com.SaaS.Constructora.inventory.interfaces.dto.*;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/inventory")
public class InventoryController {

    private final InventoryService service;

    InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    InventorySummaryResponse summary(@CurrentUser AuthenticatedUser user, @PathVariable UUID projectId) {
        return service.getSummary(user.tenantId(), projectId, user.userId());
    }

    @GetMapping("/materials")
    Page<MaterialResponse> listMaterials(@CurrentUser AuthenticatedUser user,
                                         @PathVariable UUID projectId,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return service.listMaterials(user.tenantId(), projectId, user.userId(), PageRequest.of(Math.max(page, 0), Math.max(size, 1)));
    }

    @GetMapping("/materials/{materialId}")
    MaterialResponse getMaterial(@CurrentUser AuthenticatedUser user,
                                 @PathVariable UUID projectId,
                                 @PathVariable UUID materialId) {
        return service.getMaterial(user.tenantId(), projectId, materialId, user.userId());
    }

    @PostMapping("/materials")
    ResponseEntity<MaterialPurchaseResponse> createMaterial(@CurrentUser AuthenticatedUser user,
                                                            @PathVariable UUID projectId,
                                                            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                            @Valid @RequestBody CreateMaterialRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createMaterial(user.tenantId(), projectId, user.userId(), user.role(), request, idempotencyKey));
    }

    @PostMapping("/materials/{materialId}/purchases")
    ResponseEntity<MaterialPurchaseResponse> addPurchase(@CurrentUser AuthenticatedUser user,
                                                         @PathVariable UUID projectId,
                                                         @PathVariable UUID materialId,
                                                         @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                         @Valid @RequestBody AddPurchaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addPurchase(user.tenantId(), projectId, materialId, user.userId(), user.role(), request, idempotencyKey));
    }

    @PostMapping("/materials/{materialId}/consumptions")
    ResponseEntity<ConsumptionResultResponse> addConsumption(@CurrentUser AuthenticatedUser user,
                                                             @PathVariable UUID projectId,
                                                             @PathVariable UUID materialId,
                                                             @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                             @Valid @RequestBody AddConsumptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addConsumption(user.tenantId(), projectId, materialId, user.userId(), user.role(), request, idempotencyKey));
    }

    @GetMapping("/movements")
    Page<MovementResponse> movements(@CurrentUser AuthenticatedUser user,
                                     @PathVariable UUID projectId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return service.listMovements(user.tenantId(), projectId, user.userId(), PageRequest.of(Math.max(page, 0), Math.max(size, 1)));
    }

    @GetMapping("/expenses")
    Page<ExpenseResponse> listExpenses(@CurrentUser AuthenticatedUser user,
                                       @PathVariable UUID projectId,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return service.listExpenses(user.tenantId(), projectId, user.userId(), PageRequest.of(Math.max(page, 0), Math.max(size, 1)));
    }

    @PostMapping("/expenses")
    ResponseEntity<ExpenseResponse> createExpense(@CurrentUser AuthenticatedUser user,
                                                  @PathVariable UUID projectId,
                                                  @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                  @Valid @RequestBody CreateExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createExpense(user.tenantId(), projectId, user.userId(), request, idempotencyKey));
    }

    @GetMapping("/incomes")
    Page<IncomeResponse> listIncomes(@CurrentUser AuthenticatedUser user,
                                     @PathVariable UUID projectId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return service.listIncomes(user.tenantId(), projectId, user.userId(), PageRequest.of(Math.max(page, 0), Math.max(size, 1)));
    }

    @PostMapping("/incomes")
    ResponseEntity<IncomeResponse> createIncome(@CurrentUser AuthenticatedUser user,
                                                @PathVariable UUID projectId,
                                                @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                @Valid @RequestBody CreateIncomeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createIncome(user.tenantId(), projectId, user.userId(), request, idempotencyKey));
    }

    @PostMapping("/purchases/{purchaseId}/reversal")
    MaterialPurchaseResponse reverse(@CurrentUser AuthenticatedUser user,
                                     @PathVariable UUID projectId,
                                     @PathVariable UUID purchaseId,
                                     @Valid @RequestBody ReversePurchaseRequest request) {
        return service.reversePurchase(user.tenantId(), projectId, purchaseId, user.userId(), user.role(), request);
    }
}
