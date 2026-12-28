package com.SaaS.Constructora.identity.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MembershipTest {

    private static Membership membership(Role role, boolean personnelCreationAllowed) {
        return new Membership(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                role, true, personnelCreationAllowed, LocalDateTime.now());
    }

    private static Membership membershipWithTaskPermission(Role role, boolean taskCreationAllowed) {
        return new Membership(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                role, MembershipStatus.ACTIVE, true, false, false,
                taskCreationAllowed, LocalDateTime.now());
    }

    private static Membership membershipWithTenantAndCrossTenantCreation(
            UUID tenantId, Role role, boolean crossTenantProjectCreationAllowed) {
        Membership base = new Membership(UUID.randomUUID(), UUID.randomUUID(), tenantId,
                role, true, false, LocalDateTime.now());
        return crossTenantProjectCreationAllowed
                ? base.withCrossTenantProjectCreationPermission(true)
                : base;
    }

    @Test
    void unAdminSiemprePuedeCrearPersonal() {
        assertTrue(membership(Role.ADMIN, false).canCreatePersonnel());
    }

    @Test
    void unMemberSinPermisoNoPuedeCrearPersonal() {
        assertFalse(membership(Role.MEMBER, false).canCreatePersonnel());
    }

    @Test
    void unMemberConPermisoPuedeCrearPersonal() {
        assertTrue(membership(Role.MEMBER, true).canCreatePersonnel());
    }

    @Test
    void elPermisoSeConservaAlCambiarDeRol() {
        Membership updated = membership(Role.MEMBER, true).withRole(Role.ADMIN);
        assertTrue(updated.isPersonnelCreationAllowed());
    }

    @Test
    void unaMembresiaInvitadaNoDaAcceso() {
        Membership invited = Membership.invited(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), Role.MEMBER, false, LocalDateTime.now());

        assertTrue(invited.isInvited());
        assertFalse(invited.isAccessible());
    }

    @Test
    void activarUnaMembresiaInvitadaLeDaAcceso() {
        Membership activated = Membership.invited(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), Role.MEMBER, false, LocalDateTime.now()).activate();

        assertFalse(activated.isInvited());
        assertTrue(activated.isAccessible());
    }

    @Test
    void unaMembresiaActivaPeroDeshabilitadaNoDaAcceso() {
        Membership disabled = new Membership(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                Role.MEMBER, false, LocalDateTime.now());

        assertFalse(disabled.isAccessible());
    }

    @Test
    void volverAInvitarDejaLaMembresiaSinAcceso() {
        Membership reinvited = membership(Role.MEMBER, false).reinvited();

        assertTrue(reinvited.isInvited());
        assertFalse(reinvited.isAccessible());
    }

    @Test
    void unAdminSiemprePuedeCrearTareas() {
        assertTrue(membershipWithTaskPermission(Role.ADMIN, false).canCreateTasks());
    }

    @Test
    void unWorkerSinPermisoNoPuedeCrearTareas() {
        assertFalse(membershipWithTaskPermission(Role.MEMBER, false).canCreateTasks());
    }

    @Test
    void unWorkerConPermisoPuedeCrearTareas() {
        assertTrue(membershipWithTaskPermission(Role.MEMBER, true).canCreateTasks());
    }

    @Test
    void elPermisoDeCrearTareasSeConservaAlCambiarDeRol() {
        Membership updated = membershipWithTaskPermission(Role.MEMBER, true)
                .withRole(Role.MEMBER);

        assertTrue(updated.isTaskCreationAllowed());
        assertTrue(updated.canCreateTasks());
    }

    @Test
    void unAdminSiemprePuedeCrearProyectoEnSuTenant() {
        UUID tenantId = UUID.randomUUID();
        Membership membership = membershipWithTenantAndCrossTenantCreation(tenantId, Role.ADMIN, false);
        assertTrue(membership.canCreateProjectIn(tenantId));
    }

    @Test
    void unMemberSinPermisoNoPuedeCrearProyectoEnSuTenant() {
        UUID ownTenant = UUID.randomUUID();
        Membership membership = membershipWithTenantAndCrossTenantCreation(ownTenant, Role.MEMBER, false);
        assertFalse(membership.canCreateProjectIn(ownTenant));
    }

    @Test
    void unMemberSinPermisoNoPuedeCrearProyectoEnOtroTenant() {
        UUID ownTenant = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        Membership membership = membershipWithTenantAndCrossTenantCreation(ownTenant, Role.MEMBER, false);
        assertFalse(membership.canCreateProjectIn(otherTenant));
    }

    @Test
    void unMemberConPermisoPuedeCrearProyectoEnSuTenant() {
        UUID tenantId = UUID.randomUUID();
        Membership membership = membershipWithTenantAndCrossTenantCreation(tenantId, Role.MEMBER, true);
        assertTrue(membership.canCreateProjectIn(tenantId));
    }

    @Test
    void unMemberConPermisoNoPuedeCrearProyectoEnOtroTenant() {
        UUID ownTenant = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        Membership membership = membershipWithTenantAndCrossTenantCreation(ownTenant, Role.MEMBER, true);
        assertTrue(membership.canCreateProjectIn(ownTenant));
        assertFalse(membership.canCreateProjectIn(otherTenant));
    }

    @Test
    void canCreateProjectInExigeQueElTenantCoincida() {
        UUID differentTenant = UUID.randomUUID();
        Membership membership = new Membership(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                Role.MEMBER, true, false, LocalDateTime.now());
        assertFalse(membership.canCreateProjectIn(differentTenant));
    }
}
