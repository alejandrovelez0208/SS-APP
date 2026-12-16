-- RF-21/22/23: campos del anuncio sobre profile (Fase 1, sin tabla ad).
ALTER TABLE profile ADD COLUMN IF NOT EXISTS ad_title VARCHAR(70);
ALTER TABLE profile ADD COLUMN IF NOT EXISTS ad_slug VARCHAR(180);
ALTER TABLE profile ADD COLUMN IF NOT EXISTS ad_status VARCHAR(20);
ALTER TABLE profile ADD COLUMN IF NOT EXISTS ad_published_at TIMESTAMP WITH TIME ZONE;

UPDATE profile
SET ad_title = LEFT(COALESCE(NULLIF(BTRIM(headline), ''), profile_name), 70)
WHERE ad_title IS NULL OR BTRIM(ad_title) = '';

UPDATE profile
SET ad_slug = profile_slug
WHERE ad_slug IS NULL OR BTRIM(ad_slug) = '';

UPDATE profile
SET ad_status = CASE WHEN status = 'PAUSED' THEN 'PAUSED' ELSE 'DRAFT' END
WHERE ad_status IS NULL;

UPDATE profile
SET ad_status = 'ACTIVE',
    ad_published_at = COALESCE(completed_at, updated_at, CURRENT_TIMESTAMP)
WHERE ad_status <> 'ACTIVE'
  AND status = 'ACTIVE'
  AND verification_level IN ('AGE_VERIFIED', 'IDENTITY_VERIFIED');

CREATE UNIQUE INDEX IF NOT EXISTS uk_profile_ad_slug ON profile (ad_slug);

CREATE TABLE IF NOT EXISTS ad_slug_history (
    id         BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES profile(id) ON DELETE CASCADE,
    old_slug   VARCHAR(180) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ad_slug_history_old_slug ON ad_slug_history (old_slug);
CREATE INDEX IF NOT EXISTS idx_ad_slug_history_profile ON ad_slug_history (profile_id);
