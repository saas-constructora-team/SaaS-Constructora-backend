package com.SaaS.Constructora.projects.infrastructure;

import com.SaaS.Constructora.projects.domain.StageColor;
import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Etapa de un proyecto. El orden se asigna al crear la etapa y puede
 * reordenarse de forma atómica. Las etapas iniciales se crean automáticamente
 * con cada proyecto.
 */
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
@Entity
@Table(name = "project_stages")
public class ProjectStage {

    public static final List<String> INITIAL_STAGE_NAMES = List.of(
            "Estudios Preliminares y Diagnóstico",
            "Anteproyecto",
            "Proyecto Ejecutivo",
            "Licencias, Permisos y Presupuesto Final",
            "Construcción",
            "Cierre, Liquidación y Entrega");

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "stage_order", nullable = false)
    private int stageOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "color", nullable = false, length = 20)
    private StageColor color = StageColor.SAGE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    protected ProjectStage() { } // requerido por JPA

    public ProjectStage(UUID tenantId, UUID projectId, String name, int stageOrder) {
        this(tenantId, projectId, name, stageOrder, StageColor.SAGE);
    }

    public ProjectStage(UUID tenantId, UUID projectId, String name, int stageOrder,
                        StageColor color) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.name = name;
        this.stageOrder = stageOrder;
        this.color = color == null ? StageColor.SAGE : color;
    }

    public static List<ProjectStage> initialStages(UUID tenantId, UUID projectId) {
        List<ProjectStage> stages = new ArrayList<>(INITIAL_STAGE_NAMES.size());
        for (int i = 0; i < INITIAL_STAGE_NAMES.size(); i++) {
            stages.add(new ProjectStage(tenantId, projectId, INITIAL_STAGE_NAMES.get(i), i + 1));
        }
        return stages;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public void rename(String name) {
        requireOpen();
        this.name = name;
    }

    /** Reubica la etapa dentro de la secuencia del proyecto. */
    public void reorder(int stageOrder) {
        this.stageOrder = stageOrder;
    }

    /** Cambia el color que representa a la etapa en el tablero. */
    public void changeColor(StageColor color) {
        this.color = color == null ? StageColor.SAGE : color;
    }

    /** Cierra la etapa. Una etapa cerrada es definitiva. */
    public void close() {
        requireOpen();
        this.closedAt = LocalDateTime.now();
    }

    private void requireOpen() {
        if (closedAt != null) {
            throw new IllegalStateException("La etapa ya está cerrada");
        }
    }

    public boolean isClosed() { return closedAt != null; }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProjectId() { return projectId; }
    public String getName() { return name; }
    public int getStageOrder() { return stageOrder; }
    public StageColor getColor() { return color; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
}
