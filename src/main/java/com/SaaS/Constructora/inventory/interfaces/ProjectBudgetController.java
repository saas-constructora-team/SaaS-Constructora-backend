package com.SaaS.Constructora.inventory.interfaces;

import com.SaaS.Constructora.inventory.application.InventoryService;
import com.SaaS.Constructora.inventory.interfaces.dto.ProjectBudgetRequest;
import com.SaaS.Constructora.inventory.interfaces.dto.ProjectBudgetResponse;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Contrato explícito para presupuesto aprobado exacto del proyecto. */
@RestController
@RequestMapping("/api/projects/{projectId}/budget")
public class ProjectBudgetController {

    private final InventoryService service;

    ProjectBudgetController(InventoryService service) {
        this.service = service;
    }

    @GetMapping
    ProjectBudgetResponse get(@CurrentUser AuthenticatedUser user, @PathVariable UUID projectId) {
        return service.getBudget(user.tenantId(), projectId, user.userId());
    }

    @PutMapping
    ProjectBudgetResponse put(@CurrentUser AuthenticatedUser user,
                              @PathVariable UUID projectId,
                              @Valid @RequestBody ProjectBudgetRequest request) {
        return service.configureBudget(user.tenantId(), projectId, user.userId(), request);
    }
}
