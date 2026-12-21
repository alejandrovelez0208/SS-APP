-- Nacionalidad del perfil como dato propio (distinto del país de residencia `country`).
-- Los perfiles existentes heredan el valor que antes se guardaba en `country` desde el registro.
ALTER TABLE profile ADD COLUMN IF NOT EXISTS nationality VARCHAR(100);

UPDATE profile
SET nationality = country
WHERE nationality IS NULL
  AND country IS NOT NULL
  AND btrim(country) <> '';
