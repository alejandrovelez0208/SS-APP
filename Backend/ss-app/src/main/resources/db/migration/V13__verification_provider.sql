-- Integración con proveedor de verificación (Didit): sesión y eventos.
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS provider_event_id VARCHAR(64);
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS provider_event_at TIMESTAMP WITH TIME ZONE;

CREATE UNIQUE INDEX IF NOT EXISTS uk_verification_request_event ON verification_request (provider_event_id);
CREATE INDEX IF NOT EXISTS idx_verification_request_provider_ref ON verification_request (provider_reference);
