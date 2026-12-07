-- Escalamiento manual de solicitudes de verificación a un administrador.
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS escalated BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS escalated_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS escalated_by VARCHAR(255);
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS escalation_reason VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_verification_request_escalated ON verification_request (escalated);
