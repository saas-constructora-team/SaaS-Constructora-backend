package com.SaaS.Constructora.projects.interfaces;
import com.SaaS.Constructora.projects.domain.LotOwnership;
import com.SaaS.Constructora.projects.domain.ProjectStatus;
import com.SaaS.Constructora.projects.domain.ProjectType;
import com.SaaS.Constructora.projects.infrastructure.Project;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        UUID tenantId,
        String name,
        String clientName,
        String location,
        String contactEmail,
        String contactPhone,
        ProjectType projectType,
        ProjectType propertyUse,
        BigDecimal estimatedArea,
        Integer occupantCount,
        String requiredSpaces,
        String styleReferences,
        BigDecimal estimatedBudgetThousands,
        BigDecimal approvedBudget,
        String budgetCurrency,
        LocalDate estimatedStartDate,
        LocalDate estimatedDeliveryDate,
        LotOwnership lotOwnership,
        boolean hasDeeds,
        boolean hasTopographicSurvey,
        boolean hasPreviousPlans,
        boolean hasSitePhotos,
        ProjectStatus status,
        LocalDateTime createdAt,
        UUID currentStageId
) {
    public static ProjectResponse from(Project p) {
        return new ProjectResponse(
                p.getId(), p.getTenantId(), p.getName(), p.getClientName(), p.getLocation(),
                p.getContactEmail(), p.getContactPhone(), p.getProjectType(), p.getPropertyUse(),
                p.getEstimatedArea(), p.getOccupantCount(), p.getRequiredSpaces(),
                p.getStyleReferences(), p.getEstimatedBudgetThousands(), p.getApprovedBudget(),
                p.getBudgetCurrency(), p.getEstimatedStartDate(),
                p.getEstimatedDeliveryDate(), p.getLotOwnership(), p.isHasDeeds(),
                p.isHasTopographicSurvey(), p.isHasPreviousPlans(), p.isHasSitePhotos(),
                p.getStatus(), p.getCreatedAt(), p.getCurrentStageId());
    }
}
