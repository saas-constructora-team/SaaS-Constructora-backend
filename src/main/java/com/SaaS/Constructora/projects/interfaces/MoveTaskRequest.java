package com.SaaS.Constructora.projects.interfaces;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
/** Etapa destino de una tarea; es obligatoria. */
public record MoveTaskRequest(@NotNull(message = "La etapa de la tarea es obligatoria") UUID stageId) { }
