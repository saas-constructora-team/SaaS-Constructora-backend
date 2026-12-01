package com.SaaS.Constructora.projects.interfaces;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Orden completo de las etapas de un proyecto, de primera a última. */
public record ReorderStagesRequest(
        @NotEmpty(message = "Se requiere al menos una etapa")
        List<@NotNull(message = "La etapa es obligatoria") UUID> stageIds) { }
