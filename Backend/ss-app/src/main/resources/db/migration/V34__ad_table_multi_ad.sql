-- RF-27/28: tabla ad separada del perfil y limites de anuncios activos por plan.
CREATE TABLE IF NOT EXISTS ad (
    id                BIGSERIAL PRIMARY KEY,
    profile_id        BIGINT NOT NULL REFERENCES profile(id) ON DELETE CASCADE,
    title             VARCHAR(70) NOT NULL,
    slug              VARCHAR(180) NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    city              VARCHAR(120),
    zone_slug         VARCHAR(80),
    summary           VARCHAR(200),
    description       VARCHAR(2000),
    price_from        NUMERIC(12, 2),
    currency          VARCHAR(3) NOT NULL DEFAULT 'COP',
    available_all_day BOOLEAN NOT NULL DEFAULT FALSE,
    schedule_from     TIME,
    schedule_to       TIME,
    cover_photo_id    BIGINT REFERENCES profile_photo(id) ON DELETE SET NULL,
    published_at      TIMESTAMP WITH TIME ZONE,
    moderation_reason VARCHAR(255),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ad_slug UNIQUE (slug)
);

CREATE INDEX IF NOT EXISTS idx_ad_profile_status ON ad (profile_id, status);
CREATE INDEX IF NOT EXISTS idx_ad_zone_status ON ad (zone_slug, status);
CREATE INDEX IF NOT EXISTS idx_ad_status_published ON ad (status, published_at);

CREATE TABLE IF NOT EXISTS ad_photo (
    id         BIGSERIAL PRIMARY KEY,
    ad_id      BIGINT NOT NULL REFERENCES ad(id) ON DELETE CASCADE,
    photo_id   BIGINT NOT NULL REFERENCES profile_photo(id) ON DELETE CASCADE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uk_ad_photo UNIQUE (ad_id, photo_id)
);

CREATE TABLE IF NOT EXISTS ad_service (
    ad_id      BIGINT NOT NULL REFERENCES ad(id) ON DELETE CASCADE,
    catalog_id BIGINT NOT NULL REFERENCES catalog(id) ON DELETE CASCADE,
    PRIMARY KEY (ad_id, catalog_id)
);

CREATE TABLE IF NOT EXISTS ad_modality (
    ad_id      BIGINT NOT NULL REFERENCES ad(id) ON DELETE CASCADE,
    catalog_id BIGINT NOT NULL REFERENCES catalog(id) ON DELETE CASCADE,
    PRIMARY KEY (ad_id, catalog_id)
);

ALTER TABLE ad_slug_history ADD COLUMN IF NOT EXISTS ad_id BIGINT REFERENCES ad(id) ON DELETE CASCADE;

-- Backfill: 1 anuncio por perfil existente desde los campos actuales de profile.
INSERT INTO ad (profile_id, title, slug, status, city, zone_slug, summary, description,
                price_from, currency, available_all_day, schedule_from, schedule_to,
                cover_photo_id, published_at, created_at, updated_at)
SELECT p.id,
       LEFT(COALESCE(NULLIF(BTRIM(p.ad_title), ''), NULLIF(BTRIM(p.headline), ''), p.profile_name), 70),
       COALESCE(NULLIF(BTRIM(p.ad_slug), ''), p.profile_slug),
       CASE
           WHEN p.ad_status IN ('DRAFT', 'ACTIVE', 'PAUSED', 'PENDING_REVIEW', 'REJECTED') THEN p.ad_status
           ELSE 'DRAFT'
       END,
       p.city,
       p.zone_slug,
       LEFT(COALESCE(p.about_short, p.headline, ''), 200),
       COALESCE(p.about_long, p.about_short),
       p.basic_rate,
       COALESCE(p.currency, 'COP'),
       p.available_all_day,
       p.schedule_from,
       p.schedule_to,
       (SELECT ph.id FROM profile_photo ph
        WHERE ph.profile_id = p.id
        ORDER BY ph.primary_photo DESC, ph.sort_order ASC, ph.id ASC
        LIMIT 1),
       p.ad_published_at,
       p.created_at,
       p.updated_at
FROM profile p
WHERE NOT EXISTS (SELECT 1 FROM ad a WHERE a.profile_id = p.id);

INSERT INTO ad_photo (ad_id, photo_id, sort_order)
SELECT a.id, ph.id, ph.sort_order
FROM ad a
JOIN profile_photo ph ON ph.profile_id = a.profile_id
WHERE NOT EXISTS (
    SELECT 1 FROM ad_photo ap WHERE ap.ad_id = a.id AND ap.photo_id = ph.id
);

INSERT INTO ad_service (ad_id, catalog_id)
SELECT a.id, ps.catalog_id
FROM ad a
JOIN profile_services ps ON ps.profile_id = a.profile_id
WHERE NOT EXISTS (
    SELECT 1 FROM ad_service s WHERE s.ad_id = a.id AND s.catalog_id = ps.catalog_id
);

INSERT INTO ad_modality (ad_id, catalog_id)
SELECT a.id, pm.catalog_id
FROM ad a
JOIN profile_modalities pm ON pm.profile_id = a.profile_id
WHERE NOT EXISTS (
    SELECT 1 FROM ad_modality m WHERE m.ad_id = a.id AND m.catalog_id = pm.catalog_id
);

UPDATE ad_slug_history h
SET ad_id = (SELECT a.id FROM ad a WHERE a.profile_id = h.profile_id)
WHERE h.ad_id IS NULL;

-- RF-28 / RF-36: limites de anuncios activos y textos de planes.
UPDATE plan SET max_profiles = 3, features = '3 anuncios activos, 3 fotos, edad verificada, sin analitica ni boosts incluidos' WHERE code = 'FREE';
UPDATE plan SET max_profiles = 3, features = '3 anuncios activos, 12 fotos, analitica, 2 boosts/mes, sello de identidad, prioridad en rotacion, garantia de contactos' WHERE code = 'PRO';
UPDATE plan SET max_profiles = 6, features = '6 anuncios activos, 4 boosts/mes, panel de agencia' WHERE code = 'AGENCY_3';
UPDATE plan SET max_profiles = 12, features = '12 anuncios activos, 12 boosts/mes, soporte prioritario' WHERE code = 'AGENCY_8';
