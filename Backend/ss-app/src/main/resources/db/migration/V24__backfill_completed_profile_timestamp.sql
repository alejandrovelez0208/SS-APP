-- Marca como completados los perfiles que ya cumplen todos los requisitos,
-- aunque no tuvieran completed_at (perfiles anteriores o editados en el panel).
UPDATE profile p
SET completed_at = COALESCE(p.updated_at, CURRENT_TIMESTAMP)
WHERE p.completed_at IS NULL
  AND p.profile_name IS NOT NULL AND btrim(p.profile_name) <> ''
  AND p.gender IS NOT NULL
  AND p.age IS NOT NULL
  AND p.height_cm IS NOT NULL
  AND p.weight_kg IS NOT NULL
  AND p.orientation IS NOT NULL
  AND p.country IS NOT NULL AND btrim(p.country) <> ''
  AND p.city IS NOT NULL AND btrim(p.city) <> ''
  AND p.phone_number IS NOT NULL AND btrim(p.phone_number) <> ''
  AND p.basic_rate IS NOT NULL
  AND EXISTS (SELECT 1 FROM profile_services ps WHERE ps.profile_id = p.id)
  AND EXISTS (SELECT 1 FROM profile_channels pc WHERE pc.profile_id = p.id);
