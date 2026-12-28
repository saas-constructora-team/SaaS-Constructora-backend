-- Permiso puntual para que un MEMBER pueda crear proyectos en la empresa de su
-- membresía cuando un ADMIN se lo concede explícitamente. Fail-closed: nadie
-- gana este permiso por defecto; los ADMIN ya pueden crear en su propio tenant.
ALTER TABLE memberships
    ADD COLUMN can_create_projects BOOLEAN NOT NULL DEFAULT FALSE;
