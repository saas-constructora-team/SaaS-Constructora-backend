-- Unifica el rol de empresa no administrador en MEMBER.
-- La ficha de personal sigue siendo "trabajador" (tabla workers), pero el rol
-- de acceso al tenant ya no distingue WORKER de MEMBER.
UPDATE memberships
SET role = 'MEMBER'
WHERE role = 'WORKER';
