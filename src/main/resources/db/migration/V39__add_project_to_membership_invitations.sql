-- Proyecto elegido al invitar. No es una asignación todavía: se materializa
-- como project_assignment cuando la invitación se acepta.
ALTER TABLE membership_invitations
    ADD COLUMN IF NOT EXISTS project_id UUID;

CREATE INDEX IF NOT EXISTS idx_membership_invitations_project
    ON membership_invitations(project_id);
