package com.SaaS.Constructora.inventory;

import com.SaaS.Constructora.inventory.application.InventoryPermissionService;
import com.SaaS.Constructora.inventory.application.InventoryService;
import com.SaaS.Constructora.inventory.domain.InventoryMovementType;
import com.SaaS.Constructora.inventory.infrastructure.*;
import com.SaaS.Constructora.inventory.interfaces.dto.*;
import com.SaaS.Constructora.projects.infrastructure.Project;
import com.SaaS.Constructora.projects.infrastructure.ProjectRepository;
import com.SaaS.Constructora.projects.infrastructure.ProjectStageRepository;
import com.SaaS.Constructora.projects.infrastructure.Task;
import com.SaaS.Constructora.projects.infrastructure.TaskRepository;
import com.SaaS.Constructora.sitelog.application.ports.SiteLogRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryServiceTest {

    private final InventoryMaterialJpaRepository materials = mock(InventoryMaterialJpaRepository.class);
    private final InventoryPurchaseJpaRepository purchases = mock(InventoryPurchaseJpaRepository.class);
    private final InventoryConsumptionJpaRepository consumptions = mock(InventoryConsumptionJpaRepository.class);
    private final InventoryMovementJpaRepository movements = mock(InventoryMovementJpaRepository.class);
    private final InventoryExpenseJpaRepository expenses = mock(InventoryExpenseJpaRepository.class);
    private final InventoryIncomeJpaRepository incomes = mock(InventoryIncomeJpaRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final ProjectStageRepository stages = mock(ProjectStageRepository.class);
    private final TaskRepository tasks = mock(TaskRepository.class);
    private final InventoryPermissionService permissions = mock(InventoryPermissionService.class);
    private final SiteLogRecordRepository siteLogRecords = mock(SiteLogRecordRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

    private final UUID tenantId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private Project project;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        reset(materials, purchases, consumptions, movements, expenses, incomes, projects, stages, tasks,
            permissions, siteLogRecords, events);
        project = new Project(tenantId, "Proyecto", "Cliente", "Cali");
        project.configureApprovedBudget(new BigDecimal("1000"), "COP");
        when(projects.findByIdAndTenantIdForUpdate(projectId, tenantId)).thenReturn(Optional.of(project));
        when(purchases.sumTotalByTenantIdAndProjectIdAndStatus(any(), any(), any())).thenReturn(BigDecimal.ZERO);
        when(expenses.sumAmountByTenantIdAndProjectId(any(), any())).thenReturn(BigDecimal.ZERO);
        when(incomes.sumAmountByTenantIdAndProjectId(any(), any())).thenReturn(BigDecimal.ZERO);
        service = new InventoryService(materials, purchases, consumptions, movements, expenses, incomes,
                projects, stages, tasks, permissions, siteLogRecords, events);
    }

    @Test
    void createMaterialRegistersInitialPurchaseAndMovement() {
        when(materials.existsByProjectIdAndNameIgnoreCase(projectId, "Cemento")).thenReturn(false);

        var result = service.createMaterial(tenantId, projectId, userId, null,
                new CreateMaterialRequest(" Cemento ", " Gris ", " Obra ", " bolsa ",
                        new BigDecimal("2"), new BigDecimal("10"), LocalDate.parse("2026-12-01"), " nota ", null), null);

        assertNotNull(result);
        verify(materials).save(any(InventoryMaterialEntity.class));
        verify(purchases).save(any(InventoryPurchaseEntity.class));
        verify(movements).save(any(InventoryMovementEntity.class));
    }

        @Test
        void listMaterialsPagesTheTenantProjectMaterials() {
        var first = material("Arena", "3");
        var second = material("Cemento", "4");
        when(materials.findByTenantIdAndProjectIdOrderByNameAsc(tenantId, projectId))
            .thenReturn(List.of(first, second));

        var page = service.listMaterials(tenantId, projectId, userId, PageRequest.of(0, 1));

        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getNumberOfElements());
        assertEquals("Arena", page.getContent().getFirst().name());
        }

        @Test
        void listMaterialsReturnsAnEmptyPagePastTheEnd() {
        when(materials.findByTenantIdAndProjectIdOrderByNameAsc(tenantId, projectId))
            .thenReturn(List.of(material("Arena", "3")));

        var page = service.listMaterials(tenantId, projectId, userId, PageRequest.of(3, 10));

        assertEquals(1, page.getTotalElements());
        assertEquals(0, page.getNumberOfElements());
        }

        @Test
        void getMaterialMapsTheTenantScopedMaterial() {
        var material = material("Arena", "3");
        when(materials.findByIdAndTenantIdAndProjectId(material.getId(), tenantId, projectId))
            .thenReturn(Optional.of(material));

        var result = service.getMaterial(tenantId, projectId, material.getId(), userId);

        assertEquals("Arena", result.name());
        assertEquals(new BigDecimal("3"), result.availableQuantity());
        }

        @Test
        void addPurchaseIncreasesStockAndRecordsMovement() {
        var material = material("Cemento", "5");
        when(materials.findByIdAndTenantIdAndProjectIdForUpdate(material.getId(), tenantId, projectId))
            .thenReturn(Optional.of(material));

        var result = service.addPurchase(tenantId, projectId, material.getId(), userId, null,
            new AddPurchaseRequest(new BigDecimal("2"), new BigDecimal("3"),
                LocalDate.parse("2026-12-02"), " nota ", null), null);

        assertEquals(new BigDecimal("7.0000"), material.getAvailableQuantity());
        assertNotNull(result);
        verify(materials).save(material);
        verify(purchases).save(any(InventoryPurchaseEntity.class));
        verify(movements).save(any(InventoryMovementEntity.class));
        }

        @Test
        void addConsumptionDecreasesStockAndRecordsMovement() {
        var material = material("Cemento", "5");
        when(materials.findByIdAndTenantIdAndProjectIdForUpdate(material.getId(), tenantId, projectId))
            .thenReturn(Optional.of(material));

        var result = service.addConsumption(tenantId, projectId, material.getId(), userId, null,
            new AddConsumptionRequest(new BigDecimal("2"), " Uso en obra ", null, null), null);

        assertEquals(new BigDecimal("3.0000"), material.getAvailableQuantity());
        assertNotNull(result);
        verify(consumptions).save(any(InventoryConsumptionEntity.class));
        verify(movements).save(any(InventoryMovementEntity.class));
        }

        @Test
        void addConsumptionForTaskValidatesTaskAndLinksIt() {
        var material = material("Cemento", "5");
        UUID taskId = UUID.randomUUID();
        Task task = new Task(tenantId, projectId, userId, "Tarea", null, UUID.randomUUID(), null, null, null);
        // set id via reflection-like not needed; just stub by returning task from repo and ensuring projectId matches
        when(materials.findByIdAndTenantIdAndProjectIdForUpdate(material.getId(), tenantId, projectId))
            .thenReturn(Optional.of(material));
        when(tasks.findByIdAndTenantId(taskId, tenantId)).thenReturn(Optional.of(task));

        service.addConsumption(tenantId, projectId, material.getId(), userId, null,
            new AddConsumptionRequest(new BigDecimal("2"), " Uso en tarea ", null, taskId, null), null);

        var captor = org.mockito.ArgumentCaptor.forClass(InventoryConsumptionEntity.class);
        verify(consumptions).save(captor.capture());
        assertEquals(taskId, captor.getValue().getTaskId());
        assertEquals(new BigDecimal("3.0000"), material.getAvailableQuantity());
        }

        @Test
        void reversePurchaseRemovesItsStockAndRecordsReversal() {
        var material = material("Cemento", "5");
        UUID purchaseId = UUID.randomUUID();
        var purchase = new InventoryPurchaseEntity(purchaseId, tenantId, projectId, material.getId(),
            new BigDecimal("2"), new BigDecimal("3"), new BigDecimal("6"),
            LocalDate.parse("2026-12-02"), null, userId, Instant.now(), null);
        when(materials.findByIdAndTenantIdAndProjectIdForUpdate(material.getId(), tenantId, projectId))
            .thenReturn(Optional.of(material));
        when(purchases.findByIdAndTenantIdAndProjectIdForUpdate(purchaseId, tenantId, projectId))
            .thenReturn(Optional.of(purchase));

        var result = service.reversePurchase(tenantId, projectId, purchaseId, userId, null,
            new ReversePurchaseRequest(" Error de registro "));

        assertEquals(new BigDecimal("3"), material.getAvailableQuantity());
        assertEquals("Error de registro", purchase.getReversalReason());
        assertNotNull(result);
        verify(movements).save(any(InventoryMovementEntity.class));
        }

        @Test
        void configureBudgetNormalizesCurrencyAndPublishesChange() {
        var result = service.configureBudget(tenantId, projectId, userId,
            new ProjectBudgetRequest(new BigDecimal("500"), " usd "));

        assertEquals(new BigDecimal("500.00"), result.approvedBudget());
        assertEquals("USD", result.currency());
        verify(projects).save(project);
        verify(events).publishEvent(any(com.SaaS.Constructora.shared.events.ProjectChanged.class));
        }

        @Test
        void createExpenseTrimsTextAndPersistsTheExpense() {
        var result = service.createExpense(tenantId, projectId, userId,
            new CreateExpenseRequest(" Transporte ", new BigDecimal("25"),
                LocalDate.parse("2026-12-03"), " Logística ", " nota ", null), null);

        assertEquals("Transporte", result.description());
        assertEquals("Logística", result.category());
        verify(expenses).save(any(InventoryExpenseEntity.class));
        }

        @Test
        void createIncomeAlsoCreatesSiteLogEntry() {
        when(permissions.requireManageBudget(tenantId, projectId, userId)).thenReturn(project);
        when(siteLogRecords.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.createIncome(tenantId, projectId, userId,
            new CreateIncomeRequest(" Anticipo ", new BigDecimal("100"),
                LocalDate.parse("2026-12-03"), null, " nota ", null), null);

        assertEquals("Anticipo", result.description());
        verify(incomes).save(any(InventoryIncomeEntity.class));
        verify(siteLogRecords).save(any());
        verify(events, org.mockito.Mockito.times(2)).publishEvent(any(com.SaaS.Constructora.shared.events.ProjectChanged.class));
        }

        @Test
        void getBudgetAndSummaryCombineLedgerTotals() {
        when(permissions.requireViewCosts(tenantId, projectId, userId)).thenReturn(project);
        when(purchases.sumTotalByTenantIdAndProjectIdAndStatus(any(), any(), any()))
            .thenReturn(new BigDecimal("10"));
        when(expenses.sumAmountByTenantIdAndProjectId(tenantId, projectId)).thenReturn(new BigDecimal("2.50"));
        when(incomes.sumAmountByTenantIdAndProjectId(tenantId, projectId)).thenReturn(new BigDecimal("3"));
        when(materials.countByTenantIdAndProjectId(tenantId, projectId)).thenReturn(4L);
        when(materials.countByTenantIdAndProjectIdAndAvailableQuantityLessThanEqual(any(), any(), any()))
            .thenReturn(1L);

        var budget = service.getBudget(tenantId, projectId, userId);
        var summary = service.getSummary(tenantId, projectId, userId);

        assertEquals(new BigDecimal("1000"), budget.approvedBudget());
        assertEquals(new BigDecimal("12.50"), summary.totalExpenses());
        assertEquals(new BigDecimal("3.00"), summary.totalIncome());
        assertEquals(4, summary.totalMaterials());
        assertEquals(1, summary.lowStockMaterials());
        }

        @Test
        void listMovementsExpensesAndIncomesMapsRows() {
        UUID materialId = UUID.randomUUID();
        var movement = new InventoryMovementEntity(UUID.randomUUID(), tenantId, projectId, materialId,
            InventoryMovementType.PURCHASE, new BigDecimal("2"), new BigDecimal("3"),
            new BigDecimal("6"), userId, Instant.now(), UUID.randomUUID(), null, "nota");
        var expense = new InventoryExpenseEntity(UUID.randomUUID(), tenantId, projectId, "Flete",
            new BigDecimal("6"), LocalDate.parse("2026-12-03"), null, null, userId, Instant.now(), null);
        var income = new InventoryIncomeEntity(UUID.randomUUID(), tenantId, projectId, "Anticipo",
            new BigDecimal("20"), LocalDate.parse("2026-12-03"), null, null, userId, Instant.now(), null);
        when(movements.findByTenantIdAndProjectId(any(), any(), any()))
            .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(movement)));
        when(expenses.findByTenantIdAndProjectId(any(), any(), any()))
            .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(expense)));
        when(incomes.findByTenantIdAndProjectId(any(), any(), any()))
            .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(income)));

        assertEquals(1, service.listMovements(tenantId, projectId, userId, PageRequest.of(0, 20)).getTotalElements());
        assertEquals(1, service.listExpenses(tenantId, projectId, userId, PageRequest.of(0, 20)).getTotalElements());
        assertEquals(1, service.listIncomes(tenantId, projectId, userId, PageRequest.of(0, 20)).getTotalElements());
        }

        @Test
        void createMaterialReplaysMatchingIdempotentPurchase() {
        String key = "material-key";
        UUID materialId = UUID.randomUUID();
        var material = material("Cemento", "2");
        var purchase = purchase(UUID.randomUUID(), materialId, "2", "10", key);
        var request = new CreateMaterialRequest("Cemento", null, null, "bolsa", new BigDecimal("2"),
            new BigDecimal("10"), LocalDate.parse("2026-12-01"), null, key);
        when(purchases.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key))
            .thenReturn(Optional.of(purchase));
        when(materials.findByIdAndTenantIdAndProjectId(materialId, tenantId, projectId))
            .thenReturn(Optional.of(material));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.of(project));

        var result = service.createMaterial(tenantId, projectId, userId, null, request, null);

        assertNotNull(result);
        verify(materials, org.mockito.Mockito.never()).save(any());
        }

        @Test
        void addPurchaseReplaysMatchingIdempotentRequest() {
        String key = "purchase-key";
        UUID materialId = UUID.randomUUID();
        var material = material("Cemento", "2");
        var purchase = purchase(UUID.randomUUID(), materialId, "2", "3", key);
        when(purchases.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key))
            .thenReturn(Optional.of(purchase));
        when(materials.findByIdAndTenantIdAndProjectId(materialId, tenantId, projectId))
            .thenReturn(Optional.of(material));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.of(project));

        var result = service.addPurchase(tenantId, projectId, materialId, userId, null,
            new AddPurchaseRequest(new BigDecimal("2"), new BigDecimal("3"),
                purchase.getPurchaseDate(), null, key), null);

        assertNotNull(result);
        verify(materials, org.mockito.Mockito.never()).save(any());
        }

        @Test
        void addConsumptionReplaysMatchingIdempotentRequest() {
        String key = "consumption-key";
        UUID materialId = UUID.randomUUID();
        var material = material("Cemento", "2");
        var consumption = new InventoryConsumptionEntity(UUID.randomUUID(), tenantId, projectId, materialId,
            new BigDecimal("1"), "uso", null, userId, Instant.now(), key);
        when(consumptions.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key))
            .thenReturn(Optional.of(consumption));
        when(materials.findByIdAndTenantIdAndProjectId(materialId, tenantId, projectId))
            .thenReturn(Optional.of(material));
        when(projects.findByIdAndTenantId(projectId, tenantId)).thenReturn(Optional.of(project));

        var result = service.addConsumption(tenantId, projectId, materialId, userId, null,
            new AddConsumptionRequest(new BigDecimal("1"), " uso ", null, key), null);

        assertNotNull(result);
        verify(consumptions, org.mockito.Mockito.never()).save(any());
        }

        @Test
        void createExpenseRejectsReusingKeyWithDifferentData() {
        String key = "expense-key";
        var existing = new InventoryExpenseEntity(UUID.randomUUID(), tenantId, projectId, "Flete",
            new BigDecimal("25"), LocalDate.parse("2026-12-03"), null, null, userId, Instant.now(), key);
        when(expenses.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key))
            .thenReturn(Optional.of(existing));

        assertThrows(com.SaaS.Constructora.shared.api.BusinessRuleException.class,
            () -> service.createExpense(tenantId, projectId, userId,
                new CreateExpenseRequest("Flete", new BigDecimal("26"),
                    LocalDate.parse("2026-12-03"), null, null, key), null));
        }

        @Test
        void addConsumptionRejectsQuantityAboveAvailableStock() {
        UUID materialId = UUID.randomUUID();
        var material = material("Cemento", "1");
        when(materials.findByIdAndTenantIdAndProjectIdForUpdate(materialId, tenantId, projectId))
            .thenReturn(Optional.of(material));

        assertThrows(com.SaaS.Constructora.shared.api.BusinessRuleException.class,
            () -> service.addConsumption(tenantId, projectId, materialId, userId, null,
                new AddConsumptionRequest(new BigDecimal("2"), "uso", null, null), null));
        }

        @Test
        void createMaterialRejectsDuplicateName() {
        when(materials.existsByProjectIdAndNameIgnoreCase(projectId, "Cemento")).thenReturn(true);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> service.createMaterial(tenantId, projectId, userId, null,
                new CreateMaterialRequest("Cemento", null, null, "bolsa", new BigDecimal("2"),
                    new BigDecimal("10"), LocalDate.parse("2026-12-01"), null, null), null));
        }

        @Test
        void configureBudgetRejectsAmountBelowExistingNetExpenses() {
        when(purchases.sumTotalByTenantIdAndProjectIdAndStatus(any(), any(), any()))
            .thenReturn(new BigDecimal("80"));
        when(expenses.sumAmountByTenantIdAndProjectId(tenantId, projectId)).thenReturn(new BigDecimal("20"));

        assertThrows(com.SaaS.Constructora.shared.api.BusinessRuleException.class,
            () -> service.configureBudget(tenantId, projectId, userId,
                new ProjectBudgetRequest(new BigDecimal("50"), null)));
        }

        private InventoryMaterialEntity material(String name, String quantity) {
        return new InventoryMaterialEntity(UUID.randomUUID(), tenantId, projectId, name, null,
            "Material", "unidad", new BigDecimal(quantity), Instant.now());
        }

        private InventoryPurchaseEntity purchase(UUID purchaseId, UUID materialId, String quantity,
                             String unitPrice, String idempotencyKey) {
        BigDecimal qty = new BigDecimal(quantity);
        BigDecimal price = new BigDecimal(unitPrice);
        return new InventoryPurchaseEntity(purchaseId, tenantId, projectId, materialId, qty, price,
            qty.multiply(price), LocalDate.parse("2026-12-01"), null, userId, Instant.now(), idempotencyKey);
        }
}