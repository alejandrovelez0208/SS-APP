-- HU-04: un perfil con anuncios ACTIVE no debe quedar en estado DRAFT.
-- Backfill de perfiles existentes (incluye 18, 19 y 20 en local).
UPDATE profile p
SET status = 'ACTIVE'
WHERE p.status = 'DRAFT'
  AND EXISTS (
    SELECT 1 FROM ad a
    WHERE a.profile_id = p.id
      AND a.status = 'ACTIVE'
  );
