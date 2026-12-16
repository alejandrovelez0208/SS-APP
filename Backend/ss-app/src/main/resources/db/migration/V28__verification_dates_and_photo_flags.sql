-- RF-01: fechas de verificacion por nivel.
ALTER TABLE profile ADD COLUMN IF NOT EXISTS age_verified_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE profile ADD COLUMN IF NOT EXISTS identity_verified_at TIMESTAMP WITH TIME ZONE;

-- RF-02: marca por foto verificada.
ALTER TABLE profile_photo ADD COLUMN IF NOT EXISTS photos_verified BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE profile p
SET age_verified_at = COALESCE(
        (SELECT MAX(r.reviewed_at)
         FROM verification_request r
         WHERE r.status = 'APPROVED'
           AND (r.profile_id = p.id OR (r.level = 'ACCOUNT' AND r.account_id = p.account_id))),
        p.photos_verified_at,
        p.updated_at,
        CURRENT_TIMESTAMP
    )
WHERE p.verification_level <> 'NONE'
  AND p.age_verified_at IS NULL;

UPDATE profile p
SET identity_verified_at = COALESCE(
        (SELECT MAX(r.reviewed_at)
         FROM verification_request r
         WHERE r.status = 'APPROVED'
           AND (r.profile_id = p.id OR (r.level = 'ACCOUNT' AND r.account_id = p.account_id))),
        p.age_verified_at,
        p.updated_at,
        CURRENT_TIMESTAMP
    )
WHERE p.verification_level = 'IDENTITY_VERIFIED'
  AND p.identity_verified_at IS NULL;

UPDATE profile_photo ph
SET photos_verified = TRUE
WHERE ph.photos_verified = FALSE
  AND ph.moderation_status = 'APPROVED'
  AND ph.visibility = 'PUBLIC'
  AND EXISTS (
      SELECT 1 FROM profile p
      WHERE p.id = ph.profile_id
        AND p.photos_verified_at IS NOT NULL
  );
