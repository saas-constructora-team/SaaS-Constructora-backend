package com.SaaS.Constructora.shared.events;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * La persona aceptó una invitación y su membresía quedó activa.
 * <p>
 * Si la invitación incluía un proyecto, projects crea la asignación
 * correspondiente. {@code projectId} puede ser nulo cuando la invitación no
 * vinculaba ningún proyecto.
 */
public record MembershipActivated(
        UUID eventId,
        UUID tenantId,
        UUID membershipId,
        UUID userId,
        UUID projectId,
        UUID invitedByUserId,
        LocalDateTime occurredAt) {
}
