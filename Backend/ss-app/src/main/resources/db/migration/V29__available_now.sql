-- RF-05: estado "Disponible ahora" con expiracion.
ALTER TABLE profile ADD COLUMN IF NOT EXISTS available_now_until TIMESTAMP WITH TIME ZONE;

CREATE INDEX IF NOT EXISTS idx_profile_available_now ON profile (available_now_until);
