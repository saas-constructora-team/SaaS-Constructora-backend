package com.SaaS.Constructora.projects.interfaces;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Estado destino de una tarea; es obligatorio. */
public record ChangeTaskStatusRequest(@NotNull(message = "El estado de la tarea es obligatorio") UUID statusId) { }
