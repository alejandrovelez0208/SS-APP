-- Fotos verificadas por moderación.
ALTER TABLE profile ADD COLUMN IF NOT EXISTS photos_verified_at TIMESTAMP WITH TIME ZONE;
