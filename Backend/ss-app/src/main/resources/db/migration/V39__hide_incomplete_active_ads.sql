-- Oculta anuncios activos heredados que no cumplen los requisitos actuales de publicacion:
-- zona/ciudad, foto de portada aprobada y perfil no inactivo. Vuelven a DRAFT para que
-- el propietario los complete y los publique de nuevo.
UPDATE ad a
SET status = 'DRAFT',
    published_at = NULL,
    moderation_reason = 'Anuncio oculto: completa la zona y una foto de portada aprobada para volver a publicarlo.'
WHERE a.status = 'ACTIVE'
  AND (
    a.city IS NULL OR TRIM(a.city) = ''
    OR a.zone_slug IS NULL OR TRIM(a.zone_slug) = ''
    OR a.cover_photo_id IS NULL
    OR NOT EXISTS (
      SELECT 1
      FROM profile_photo pp
      WHERE pp.id = a.cover_photo_id
        AND pp.moderation_status = 'APPROVED'
    )
    OR EXISTS (
      SELECT 1
      FROM profile p
      WHERE p.id = a.profile_id
        AND p.status = 'INACTIVE'
    )
  );
