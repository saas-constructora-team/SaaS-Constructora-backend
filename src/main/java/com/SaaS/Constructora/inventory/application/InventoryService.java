package com.SaaS.Constructora.inventory.application;

import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.inventory.domain.InventoryMovementType;
import com.SaaS.Constructora.inventory.domain.InventoryPurchaseStatus;
import com.SaaS.Constructora.inventory.infrastructure.*;
import com.SaaS.Constructora.inventory.interfaces.dto.*;
import com.SaaS.Constructora.projects.infrastructure.Project;
import com.SaaS.Constructora.projects.infrastructure.ProjectRepository;
import com.SaaS.Constructora.projects.infrastructure.ProjectStageRepository;
import com.SaaS.Constructora.projects.infrastructure.TaskRepository;
import com.SaaS.Constructora.shared.api.BusinessRuleException;
import com.SaaS.Constructora.shared.events.ProjectChanged;
import com.SaaS.Constructora.sitelog.application.ports.SiteLogRecordRepository;
import com.SaaS.Constructora.sitelog.domain.SiteLogRecord;
import com.SaaS.Constructora.sitelog.domain.SiteLogStatus;
import com.SaaS.Constructora.sitelog.domain.SiteLogType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Service
public class InventoryService {

    private static final BigDecimal LOW_STOCK_THRESHOLD = new BigDecimal("5");
    private static final int MAX_PAGE_SIZE = 100;

    private final InventoryMaterialJpaRepository materials;
    private final InventoryPurchaseJpaRepository purchases;
    private final InventoryConsumptionJpaRepository consumptions;
    private final InventoryMovementJpaRepository movements;
    private final InventoryExpenseJpaRepository expenseRecords;
    private final InventoryIncomeJpaRepository incomeRecords;
    private final ProjectRepository projects;
    private final ProjectStageRepository stages;
    private final TaskRepository tasks;
    private final InventoryPermissionService permissions;
    private final SiteLogRecordRepository siteLogRecords;
    private final ApplicationEventPublisher events;

    public InventoryService(InventoryMaterialJpaRepository materials, InventoryPurchaseJpaRepository purchases,
                            InventoryConsumptionJpaRepository consumptions, InventoryMovementJpaRepository movements,
                            InventoryExpenseJpaRepository expenseRecords, InventoryIncomeJpaRepository incomeRecords,
                            ProjectRepository projects, ProjectStageRepository stages, TaskRepository tasks,
                            InventoryPermissionService permissions, SiteLogRecordRepository siteLogRecords,
                            ApplicationEventPublisher events) {
        this.materials = materials;
        this.purchases = purchases;
        this.consumptions = consumptions;
        this.movements = movements;
        this.expenseRecords = expenseRecords;
        this.incomeRecords = incomeRecords;
        this.projects = projects;
        this.stages = stages;
        this.tasks = tasks;
        this.permissions = permissions;
        this.siteLogRecords = siteLogRecords;
        this.events = events;
    }

    @Transactional
    public ProjectBudgetResponse configureBudget(UUID tenantId, UUID projectId, UUID userId, ProjectBudgetRequest request) {
        permissions.requireManageBudget(tenantId, projectId, userId);
        Project project = projects.findByIdAndTenantIdForUpdate(projectId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        BigDecimal approved = scaleMoney(request.approvedBudget());
        String currency = normalizeCurrency(request.currency());
        BigDecimal expenses = totalExpenses(tenantId, projectId);
        BigDecimal income = totalIncome(tenantId, projectId);
        if (approved.add(income).compareTo(expenses) < 0) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "INSUFFICIENT_BUDGET",
                    "El presupuesto aprobado no cubre el gasto ya contabilizado");
        }
        project.configureApprovedBudget(approved, currency);
        projects.save(project);
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.PROJECT, projectId, userId));
        return new ProjectBudgetResponse(project.getApprovedBudget(), project.getBudgetCurrency());
    }

    @Transactional(readOnly = true)
    public ProjectBudgetResponse getBudget(UUID tenantId, UUID projectId, UUID userId) {
        Project project = permissions.requireViewCosts(tenantId, projectId, userId);
        return new ProjectBudgetResponse(project.getApprovedBudget(), project.getBudgetCurrency());
    }

    @Transactional(readOnly = true)
    public InventorySummaryResponse getSummary(UUID tenantId, UUID projectId, UUID userId) {
        Project project = permissions.requireViewCosts(tenantId, projectId, userId);
        BigDecimal approved = project.getApprovedBudget();
        BigDecimal purchaseExpenses = purchaseExpenses(tenantId, projectId);
        BigDecimal otherExpenses = otherExpenses(tenantId, projectId);
        BigDecimal expenses = purchaseExpenses.add(otherExpenses).setScale(2, RoundingMode.HALF_UP);
        BigDecimal income = totalIncome(tenantId, projectId);
        BigDecimal available = availableBudget(approved, expenses, income);
        long totalMaterials = materials.countByTenantIdAndProjectId(tenantId, projectId);
        long lowStock = materials.countByTenantIdAndProjectIdAndAvailableQuantityLessThanEqual(tenantId, projectId, LOW_STOCK_THRESHOLD);
        return new InventorySummaryResponse(approved, purchaseExpenses, otherExpenses, expenses, income, available,
                project.getBudgetCurrency(), totalMaterials, lowStock);
    }

    @Transactional(readOnly = true)
    public Page<MaterialResponse> listMaterials(UUID tenantId, UUID projectId, UUID userId, Pageable pageable) {
        permissions.requireView(tenantId, projectId, userId);
        Pageable safe = safePage(pageable, Sort.by(Sort.Direction.ASC, "name").and(Sort.by(Sort.Direction.DESC, "createdAt")));
        // Simple: list all then page manually? better repository page; for now use list and PageImpl-like via manual. 
        var list = materials.findByTenantIdAndProjectIdOrderByNameAsc(tenantId, projectId);
        int start = (int) safe.getOffset();
        int end = Math.min(start + safe.getPageSize(), list.size());
        var content = start >= list.size() ? java.util.List.<MaterialResponse>of() : list.subList(start, end).stream().map(MaterialResponse::from).toList();
        return new org.springframework.data.domain.PageImpl<>(content, safe, list.size());
    }

    @Transactional(readOnly = true)
    public MaterialResponse getMaterial(UUID tenantId, UUID projectId, UUID materialId, UUID userId) {
        permissions.requireView(tenantId, projectId, userId);
        InventoryMaterialEntity material = requireMaterial(tenantId, projectId, materialId);
        return MaterialResponse.from(material);
    }

    @Transactional
    public MaterialPurchaseResponse createMaterial(UUID tenantId, UUID projectId, UUID userId, Role role, CreateMaterialRequest request, String idempotencyHeader) {
        permissions.requireManagePurchases(tenantId, projectId, userId);
        String key = resolveIdempotencyKey(request.idempotencyKey(), idempotencyHeader);
        if (key != null) {
            var existing = purchases.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key);
            if (existing.isPresent()) {
                return existingMaterialPurchase(tenantId, projectId, existing.get(), request);
            }
        }
        Project project = lockProject(tenantId, projectId);
        validateName(request.name());
        if (materials.existsByProjectIdAndNameIgnoreCase(projectId, request.name().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un material con ese nombre en el proyecto");
        }
        BigDecimal qty = scaleQty(request.quantity());
        BigDecimal unitPrice = scaleMoney(request.unitPrice());
        BigDecimal total = calcTotal(qty, unitPrice);
        ensureBudgetAvailable(project, tenantId, projectId, total);

        Instant now = Instant.now();
        InventoryMaterialEntity material = new InventoryMaterialEntity(UUID.randomUUID(), tenantId, projectId,
                request.name().trim(), trimToNull(request.description()), trimToNull(request.category()),
                request.unit().trim(), qty, now);
        materials.save(material);

        InventoryPurchaseEntity purchase = new InventoryPurchaseEntity(UUID.randomUUID(), tenantId, projectId, material.getId(),
                qty, unitPrice, total, request.purchaseDate(), trimToNull(request.notes()), userId, now, key);
        purchases.save(purchase);
        movements.save(movement(tenantId, projectId, material.getId(), InventoryMovementType.PURCHASE, qty, unitPrice, total, userId, now, purchase.getId(), null, trimToNull(request.notes())));
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.INVENTORY, material.getId(), userId));
        return new MaterialPurchaseResponse(MaterialResponse.from(material), PurchaseResponse.from(purchase), budgetResponse(project, tenantId, projectId));
    }

    @Transactional
    public MaterialPurchaseResponse addPurchase(UUID tenantId, UUID projectId, UUID materialId, UUID userId, Role role, AddPurchaseRequest request, String idempotencyHeader) {
        permissions.requireManagePurchases(tenantId, projectId, userId);
        String key = resolveIdempotencyKey(request.idempotencyKey(), idempotencyHeader);
        if (key != null) {
            var existing = purchases.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key);
            if (existing.isPresent()) {
                return existingAdditionalPurchase(tenantId, projectId, materialId, existing.get(), request);
            }
        }
        Project project = lockProject(tenantId, projectId);
        InventoryMaterialEntity material = lockMaterial(tenantId, projectId, materialId);
        BigDecimal qty = scaleQty(request.quantity());
        BigDecimal unitPrice = scaleMoney(request.unitPrice());
        BigDecimal total = calcTotal(qty, unitPrice);
        ensureBudgetAvailable(project, tenantId, projectId, total);

        Instant now = Instant.now();
        material.addStock(qty, now);
        materials.save(material);
        InventoryPurchaseEntity purchase = new InventoryPurchaseEntity(UUID.randomUUID(), tenantId, projectId, materialId,
                qty, unitPrice, total, request.purchaseDate(), trimToNull(request.notes()), userId, now, key);
        purchases.save(purchase);
        movements.save(movement(tenantId, projectId, materialId, InventoryMovementType.PURCHASE, qty, unitPrice, total, userId, now, purchase.getId(), null, trimToNull(request.notes())));
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.INVENTORY, materialId, userId));
        return new MaterialPurchaseResponse(MaterialResponse.from(material), PurchaseResponse.from(purchase), budgetResponse(project, tenantId, projectId));
    }

    @Transactional
    public ConsumptionResultResponse addConsumption(UUID tenantId, UUID projectId, UUID materialId, UUID userId, Role role, AddConsumptionRequest request, String idempotencyHeader) {
        permissions.requireRegisterConsumption(tenantId, projectId, userId);
        String key = resolveIdempotencyKey(request.idempotencyKey(), idempotencyHeader);
        if (key != null) {
            var existing = consumptions.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key);
            if (existing.isPresent()) {
                return existingConsumption(tenantId, projectId, materialId, existing.get(), request);
            }
        }
        Project project = lockProject(tenantId, projectId);
        InventoryMaterialEntity material = lockMaterial(tenantId, projectId, materialId);
        if (request.stageId() != null) {
            stages.findByIdAndTenantIdAndProjectId(request.stageId(), tenantId, projectId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Etapa no encontrada"));
        }
        if (request.taskId() != null) {
            var task = tasks.findByIdAndTenantId(request.taskId(), tenantId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));
            if (!task.getProjectId().equals(projectId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada");
            }
        }
        BigDecimal qty = scaleQty(request.quantity());
        if (material.getAvailableQuantity().compareTo(qty) < 0) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "No hay existencias suficientes para registrar el consumo");
        }
        Instant now = Instant.now();
        material.removeStock(qty, now);
        materials.save(material);
        InventoryConsumptionEntity consumption = new InventoryConsumptionEntity(UUID.randomUUID(), tenantId, projectId, materialId,
                qty, request.reason().trim(), request.stageId(), request.taskId(), userId, now, key);
        consumptions.save(consumption);
        movements.save(movement(tenantId, projectId, materialId, InventoryMovementType.CONSUMPTION, qty, null, null, userId, now, null, consumption.getId(), request.reason().trim()));
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.INVENTORY, materialId, userId));
        return new ConsumptionResultResponse(MaterialResponse.from(material), ConsumptionResponse.from(consumption), budgetResponse(project, tenantId, projectId));
    }

    @Transactional
    public MaterialPurchaseResponse reversePurchase(UUID tenantId, UUID projectId, UUID purchaseId, UUID userId, Role role, ReversePurchaseRequest request) {
        permissions.requireReversePurchases(tenantId, projectId, userId);
        Project project = lockProject(tenantId, projectId);
        InventoryPurchaseEntity purchase = purchases.findByIdAndTenantIdAndProjectIdForUpdate(purchaseId, tenantId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compra no encontrada"));
        if (purchase.getStatus() == InventoryPurchaseStatus.REVERSED) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "PURCHASE_REVERSAL_NOT_ALLOWED", "La compra ya fue reversada");
        }
        InventoryMaterialEntity material = lockMaterial(tenantId, projectId, purchase.getMaterialId());
        if (material.getAvailableQuantity().compareTo(purchase.getQuantity()) < 0) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "PURCHASE_REVERSAL_NOT_ALLOWED",
                    "No se puede reversar la compra porque dejaría existencias negativas");
        }
        Instant now = Instant.now();
        material.removeStock(purchase.getQuantity(), now);
        materials.save(material);
        purchase.reverse(request.reason().trim(), userId, now);
        purchases.save(purchase);
        movements.save(movement(tenantId, projectId, material.getId(), InventoryMovementType.PURCHASE_REVERSAL,
                purchase.getQuantity(), purchase.getUnitPrice(), purchase.getTotal(), userId, now, purchase.getId(), null, request.reason().trim()));
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.INVENTORY, material.getId(), userId));
        return new MaterialPurchaseResponse(MaterialResponse.from(material), PurchaseResponse.from(purchase), budgetResponse(project, tenantId, projectId));
    }

    @Transactional(readOnly = true)
    public Page<MovementResponse> listMovements(UUID tenantId, UUID projectId, UUID userId, Pageable pageable) {
        permissions.requireView(tenantId, projectId, userId);
        Pageable safe = safePage(pageable, Sort.by(Sort.Direction.DESC, "occurredAt").and(Sort.by(Sort.Direction.DESC, "id")));
        return movements.findByTenantIdAndProjectId(tenantId, projectId, safe).map(MovementResponse::from);
    }

    @Transactional
    public ExpenseResponse createExpense(UUID tenantId, UUID projectId, UUID userId, CreateExpenseRequest request, String idempotencyHeader) {
        permissions.requireManagePurchases(tenantId, projectId, userId);
        BigDecimal amount = scaleMoney(request.amount());
        requirePositiveAmount(amount);
        String key = resolveIdempotencyKey(request.idempotencyKey(), idempotencyHeader);
        if (key != null) {
            var existing = expenseRecords.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key);
            if (existing.isPresent()) {
                return existingExpense(existing.get(), request, amount);
            }
        }
        Project project = lockProject(tenantId, projectId);
        ensureBudgetAvailable(project, tenantId, projectId, amount);

        Instant now = Instant.now();
        InventoryExpenseEntity expense = new InventoryExpenseEntity(UUID.randomUUID(), tenantId, projectId,
                request.description().trim(), amount, request.date(), trimToNull(request.category()),
                trimToNull(request.notes()), userId, now, key);
        expenseRecords.save(expense);
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.INVENTORY, expense.getId(), userId));
        return ExpenseResponse.from(expense);
    }

    @Transactional(readOnly = true)
    public Page<ExpenseResponse> listExpenses(UUID tenantId, UUID projectId, UUID userId, Pageable pageable) {
        permissions.requireView(tenantId, projectId, userId);
        Pageable safe = safePage(pageable, Sort.by(Sort.Direction.DESC, "date").and(Sort.by(Sort.Direction.DESC, "createdAt")));
        return expenseRecords.findByTenantIdAndProjectId(tenantId, projectId, safe).map(ExpenseResponse::from);
    }

    @Transactional
    public IncomeResponse createIncome(UUID tenantId, UUID projectId, UUID userId, CreateIncomeRequest request, String idempotencyHeader) {
        Project project = permissions.requireManageBudget(tenantId, projectId, userId);
        BigDecimal amount = scaleMoney(request.amount());
        requirePositiveAmount(amount);
        String key = resolveIdempotencyKey(request.idempotencyKey(), idempotencyHeader);
        if (key != null) {
            var existing = incomeRecords.findByTenantIdAndProjectIdAndCreatedByAndIdempotencyKey(tenantId, projectId, userId, key);
            if (existing.isPresent()) {
                return existingIncome(existing.get(), request, amount);
            }
        }
        Instant now = Instant.now();
        InventoryIncomeEntity income = new InventoryIncomeEntity(UUID.randomUUID(), tenantId, projectId,
                request.description().trim(), amount, request.date(), trimToNull(request.category()),
                trimToNull(request.notes()), userId, now, key);
        incomeRecords.save(income);
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.INVENTORY, income.getId(), userId));
        createIncomeSiteLog(tenantId, projectId, userId, project, request, amount);
        return IncomeResponse.from(income);
    }

    @Transactional(readOnly = true)
    public Page<IncomeResponse> listIncomes(UUID tenantId, UUID projectId, UUID userId, Pageable pageable) {
        permissions.requireView(tenantId, projectId, userId);
        Pageable safe = safePage(pageable, Sort.by(Sort.Direction.DESC, "date").and(Sort.by(Sort.Direction.DESC, "createdAt")));
        return incomeRecords.findByTenantIdAndProjectId(tenantId, projectId, safe).map(IncomeResponse::from);
    }

    private MaterialPurchaseResponse existingMaterialPurchase(UUID tenantId, UUID projectId, InventoryPurchaseEntity existing, CreateMaterialRequest request) {
        validateSameCreate(existing, request);
        InventoryMaterialEntity material = requireMaterial(tenantId, projectId, existing.getMaterialId());
        Project project = projects.findByIdAndTenantId(projectId, tenantId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        return new MaterialPurchaseResponse(MaterialResponse.from(material), PurchaseResponse.from(existing), budgetResponse(project, tenantId, projectId));
    }

    private MaterialPurchaseResponse existingAdditionalPurchase(UUID tenantId, UUID projectId, UUID materialId, InventoryPurchaseEntity existing, AddPurchaseRequest request) {
        if (!existing.getMaterialId().equals(materialId)) throw idempotencyConflict();
        if (existing.getQuantity().compareTo(scaleQty(request.quantity())) != 0
                || existing.getUnitPrice().compareTo(scaleMoney(request.unitPrice())) != 0
                || !Objects.equals(existing.getPurchaseDate(), request.purchaseDate())) {
            throw idempotencyConflict();
        }
        InventoryMaterialEntity material = requireMaterial(tenantId, projectId, materialId);
        Project project = projects.findByIdAndTenantId(projectId, tenantId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        return new MaterialPurchaseResponse(MaterialResponse.from(material), PurchaseResponse.from(existing), budgetResponse(project, tenantId, projectId));
    }

    private ConsumptionResultResponse existingConsumption(UUID tenantId, UUID projectId, UUID materialId, InventoryConsumptionEntity existing, AddConsumptionRequest request) {
        if (!existing.getMaterialId().equals(materialId)) throw idempotencyConflict();
        if (existing.getQuantity().compareTo(scaleQty(request.quantity())) != 0
                || !Objects.equals(existing.getStageId(), request.stageId())
                || !Objects.equals(existing.getTaskId(), request.taskId())
                || !existing.getReason().equals(request.reason().trim())) {
            throw idempotencyConflict();
        }
        InventoryMaterialEntity material = requireMaterial(tenantId, projectId, materialId);
        Project project = projects.findByIdAndTenantId(projectId, tenantId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        return new ConsumptionResultResponse(MaterialResponse.from(material), ConsumptionResponse.from(existing), budgetResponse(project, tenantId, projectId));
    }

    private ExpenseResponse existingExpense(InventoryExpenseEntity existing, CreateExpenseRequest request, BigDecimal amount) {
        if (existing.getAmount().compareTo(amount) != 0
                || !Objects.equals(existing.getDate(), request.date())
                || !existing.getDescription().equals(request.description().trim())) {
            throw idempotencyConflict();
        }
        return ExpenseResponse.from(existing);
    }

    private IncomeResponse existingIncome(InventoryIncomeEntity existing, CreateIncomeRequest request, BigDecimal amount) {
        if (existing.getAmount().compareTo(amount) != 0
                || !Objects.equals(existing.getDate(), request.date())
                || !existing.getDescription().equals(request.description().trim())) {
            throw idempotencyConflict();
        }
        return IncomeResponse.from(existing);
    }

    private void validateSameCreate(InventoryPurchaseEntity existing, CreateMaterialRequest request) {
        if (existing.getQuantity().compareTo(scaleQty(request.quantity())) != 0
                || existing.getUnitPrice().compareTo(scaleMoney(request.unitPrice())) != 0
                || !Objects.equals(existing.getPurchaseDate(), request.purchaseDate())) {
            throw idempotencyConflict();
        }
    }

    private BusinessRuleException idempotencyConflict() {
        return new BusinessRuleException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT",
                "La clave de idempotencia ya fue usada con una solicitud diferente");
    }

    private Project lockProject(UUID tenantId, UUID projectId) {
        return projects.findByIdAndTenantIdForUpdate(projectId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
    }

    private InventoryMaterialEntity requireMaterial(UUID tenantId, UUID projectId, UUID materialId) {
        return materials.findByIdAndTenantIdAndProjectId(materialId, tenantId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Material no encontrado"));
    }

    private InventoryMaterialEntity lockMaterial(UUID tenantId, UUID projectId, UUID materialId) {
        return materials.findByIdAndTenantIdAndProjectIdForUpdate(materialId, tenantId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Material no encontrado"));
    }

    private void ensureBudgetAvailable(Project project, UUID tenantId, UUID projectId, BigDecimal additionalExpense) {
        BigDecimal expenses = totalExpenses(tenantId, projectId);
        BigDecimal income = totalIncome(tenantId, projectId);
        BigDecimal available = availableBudget(project.getApprovedBudget(), expenses, income);
        if (available == null || additionalExpense.compareTo(available) > 0) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "INSUFFICIENT_BUDGET",
                    "La operación supera el presupuesto disponible");
        }
    }

    private BigDecimal purchaseExpenses(UUID tenantId, UUID projectId) {
        return purchases.sumTotalByTenantIdAndProjectIdAndStatus(tenantId, projectId, InventoryPurchaseStatus.REGISTERED)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal otherExpenses(UUID tenantId, UUID projectId) {
        return expenseRecords.sumAmountByTenantIdAndProjectId(tenantId, projectId)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal totalExpenses(UUID tenantId, UUID projectId) {
        return purchaseExpenses(tenantId, projectId).add(otherExpenses(tenantId, projectId))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal totalIncome(UUID tenantId, UUID projectId) {
        return incomeRecords.sumAmountByTenantIdAndProjectId(tenantId, projectId)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal availableBudget(BigDecimal approved, BigDecimal expenses, BigDecimal income) {
        // Sin presupuesto aprobado configurado, las entradas de dinero ya registradas
        // constituyen el monto disponible para nuevas compras o gastos.
        BigDecimal base = approved == null ? BigDecimal.ZERO : approved;
        return base.add(income).subtract(expenses).setScale(2, RoundingMode.HALF_UP);
    }

    /** Toda entrada de dinero deja constancia automática en la bitácora como novedad. */
    private void createIncomeSiteLog(UUID tenantId, UUID projectId, UUID userId, Project project,
                                     CreateIncomeRequest request, BigDecimal amount) {
        String currency = project.getBudgetCurrency() == null ? "COP" : project.getBudgetCurrency();
        String what = truncate("Entrada de dinero registrada: " + request.description().trim()
                + " por " + amount.toPlainString() + " " + currency, 500);
        LocalDateTime now = LocalDateTime.now();
        SiteLogRecord record = new SiteLogRecord(UUID.randomUUID(), tenantId, projectId,
                SiteLogType.NOVEDAD, SiteLogStatus.ABIERTO, what,
                "Generado automáticamente desde el inventario del proyecto.",
                request.date().atStartOfDay(), "Inventario del proyecto", trimToNull(request.notes()),
                userId, null, now, now);
        SiteLogRecord saved = siteLogRecords.save(record);
        events.publishEvent(ProjectChanged.of(tenantId, projectId, ProjectChanged.SITE_LOG, saved.id(), userId));
    }

    private InventoryBudgetResponse budgetResponse(Project project, UUID tenantId, UUID projectId) {
        BigDecimal expenses = totalExpenses(tenantId, projectId);
        BigDecimal income = totalIncome(tenantId, projectId);
        BigDecimal available = availableBudget(project.getApprovedBudget(), expenses, income);
        return new InventoryBudgetResponse(project.getApprovedBudget(), expenses, available, project.getBudgetCurrency());
    }

    private InventoryMovementEntity movement(UUID tenantId, UUID projectId, UUID materialId, InventoryMovementType type,
                                             BigDecimal qty, BigDecimal unitPrice, BigDecimal total, UUID userId,
                                             Instant at, UUID purchaseId, UUID consumptionId, String notes) {
        return new InventoryMovementEntity(UUID.randomUUID(), tenantId, projectId, materialId, type, qty, unitPrice, total, userId, at, purchaseId, consumptionId, notes);
    }

    private void validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre es obligatorio");
        }
    }

    private void requirePositiveAmount(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto debe ser mayor a cero");
        }
    }

    private BigDecimal scaleQty(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a cero");
        }
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal scaleMoney(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio unitario no puede ser negativo");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcTotal(BigDecimal qty, BigDecimal unitPrice) {
        return qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeCurrency(String currency) {
        String c = (currency == null || currency.isBlank()) ? "COP" : currency.trim().toUpperCase();
        if (c.length() != 3) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La moneda debe tener 3 caracteres");
        return c;
    }

    private String resolveIdempotencyKey(String bodyKey, String headerKey) {
        String key = trimToNull(bodyKey);
        String header = trimToNull(headerKey);
        if (key == null) key = header;
        if (key != null && header != null && !key.equals(header)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave de idempotencia del cuerpo y el header no coinciden");
        }
        return key;
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private Pageable safePage(Pageable pageable, Sort sort) {
        int page = Math.max(pageable == null ? 0 : pageable.getPageNumber(), 0);
        int size = Math.min(Math.max(pageable == null ? 20 : pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        return PageRequest.of(page, size, sort);
    }
}
