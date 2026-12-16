-- RF-34: eventos de contacto/vista por anuncio.
ALTER TABLE profile_contact_event ADD COLUMN IF NOT EXISTS ad_id BIGINT REFERENCES ad(id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_contact_event_ad ON profile_contact_event (ad_id, event_type, occurred_at);
