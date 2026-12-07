package com.SaaS.Constructora.inventory.interfaces;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.inventory.application.InventoryService;
import com.SaaS.Constructora.inventory.interfaces.dto.*;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class InventoryControllerTest {

    @Test
    void delegatesAllInventoryRoutesUsingAuthenticatedTenant() {
        InventoryController controller = new InventoryController(mock(InventoryService.class));
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID purchaseId = UUID.randomUUID();
        AuthenticatedUser user = new AuthenticatedUser(userId, tenantId, Role.ADMIN);

        controller.summary(user, projectId);
        controller.listMaterials(user, projectId, -2, 0);
        controller.getMaterial(user, projectId, materialId);
        assertEquals(HttpStatus.CREATED, controller.createMaterial(user, projectId, null,
                new CreateMaterialRequest("Cemento", null, null, "bolsa", BigDecimal.ONE,
                        BigDecimal.ZERO, LocalDate.now(), null, null)).getStatusCode());
        assertEquals(HttpStatus.CREATED, controller.addPurchase(user, projectId, materialId, null,
                new AddPurchaseRequest(BigDecimal.ONE, BigDecimal.ZERO, LocalDate.now(), null, null)).getStatusCode());
        assertEquals(HttpStatus.CREATED, controller.addConsumption(user, projectId, materialId, null,
                new AddConsumptionRequest(BigDecimal.ONE, "Uso", null, null)).getStatusCode());
        controller.movements(user, projectId, 0, 20);
        controller.listExpenses(user, projectId, 0, 20);
        assertEquals(HttpStatus.CREATED, controller.createExpense(user, projectId, null,
                new CreateExpenseRequest("Flete", BigDecimal.ONE, LocalDate.now(), null, null, null)).getStatusCode());
        controller.listIncomes(user, projectId, 0, 20);
        assertEquals(HttpStatus.CREATED, controller.createIncome(user, projectId, null,
                new CreateIncomeRequest("Anticipo", BigDecimal.ONE, LocalDate.now(), null, null, null)).getStatusCode());
        controller.reverse(user, projectId, purchaseId, new ReversePurchaseRequest("Corrección"));
    }
}