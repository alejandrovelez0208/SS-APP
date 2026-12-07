-- Resultado de mayoría de edad explícito por solicitud.
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS age_verified BOOLEAN NOT NULL DEFAULT FALSE;
