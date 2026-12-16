-- Apelaciones de verificaciones rechazadas (RF-17).
CREATE TABLE IF NOT EXISTS verification_appeal (
    id          BIGSERIAL PRIMARY KEY,
    request_id  BIGINT NOT NULL REFERENCES verification_request(id) ON DELETE CASCADE,
    account_id  BIGINT NOT NULL REFERENCES account(id_account) ON DELETE CASCADE,
    reason      VARCHAR(500) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP WITH TIME ZONE,
    resolved_by VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_verification_appeal_request
    ON verification_appeal (request_id);
CREATE INDEX IF NOT EXISTS idx_verification_appeal_account
    ON verification_appeal (account_id);
