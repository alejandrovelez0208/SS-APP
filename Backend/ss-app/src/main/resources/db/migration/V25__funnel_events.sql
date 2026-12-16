-- Embudo interno sin datos personales (RF-19).
CREATE TABLE IF NOT EXISTS profile_verification_event (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT REFERENCES account(id_account) ON DELETE SET NULL,
    profile_id  BIGINT REFERENCES profile(id) ON DELETE SET NULL,
    event_type  VARCHAR(40) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_funnel_event_type_created
    ON profile_verification_event (event_type, created_at);
CREATE INDEX IF NOT EXISTS idx_funnel_event_account
    ON profile_verification_event (account_id);
