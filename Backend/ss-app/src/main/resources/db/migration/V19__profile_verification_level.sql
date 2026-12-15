-- Nivel de verificación por perfil.
ALTER TABLE profile ADD COLUMN IF NOT EXISTS verification_level VARCHAR(30) NOT NULL DEFAULT 'NONE';

UPDATE profile
SET verification_level = 'IDENTITY_VERIFIED'
WHERE verification_status = 'VERIFIED' AND verification_level = 'NONE';

CREATE INDEX IF NOT EXISTS idx_profile_verification_level ON profile (verification_level);
