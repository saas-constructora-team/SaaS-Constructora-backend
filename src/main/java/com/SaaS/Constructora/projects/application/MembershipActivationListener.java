package com.SaaS.Constructora.projects.application;

import com.SaaS.Constructora.shared.events.MembershipActivated;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Materializa la vinculación al proyecto elegida al invitar cuando la persona
 * acepta. Se ejecuta AFTER_COMMIT, por lo que la membresía ya está activa.
 */
@Component
public class MembershipActivationListener {

    private final ProjectAssignmentService assignmentService;

    public MembershipActivationListener(ProjectAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @ApplicationModuleListener
    public void on(MembershipActivated event) {
        assignmentService.assignOnInvitationAccepted(
                event.tenantId(), event.projectId(), event.userId(), event.invitedByUserId());
    }
}
