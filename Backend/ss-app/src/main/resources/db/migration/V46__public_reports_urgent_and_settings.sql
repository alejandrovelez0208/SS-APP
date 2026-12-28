-- Reportes publicos: anuncio reportado, prioridad de menores, rate limit por IP hasheada
-- y limite configurable de reportes por hora.
ALTER TABLE profile_report ADD COLUMN IF NOT EXISTS ad_id BIGINT;

ALTER TABLE profile_report ADD COLUMN IF NOT EXISTS urgent BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE profile_report ADD COLUMN IF NOT EXISTS reporter_ip_hash VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_profile_report_ip_created
    ON profile_report (reporter_ip_hash, created_at);

CREATE INDEX IF NOT EXISTS idx_profile_report_urgent_created
    ON profile_report (urgent, created_at);

INSERT INTO app_setting (setting_key, setting_value)
SELECT 'reports_rate_limit_per_hour', '10'
WHERE NOT EXISTS (
    SELECT 1 FROM app_setting WHERE setting_key = 'reports_rate_limit_per_hour'
);
