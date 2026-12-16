-- RF-37/38/39: limpieza del perfil, defaults de la persona en el anuncio y birth_date.
-- Orden: anadir columnas -> copiar/backfill -> validar -> eliminar columnas legacy.

ALTER TABLE ad ADD COLUMN IF NOT EXISTS featured_until TIMESTAMP WITH TIME ZONE;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS available_now_until TIMESTAMP WITH TIME ZONE;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS hair_color VARCHAR(255);
ALTER TABLE ad ADD COLUMN IF NOT EXISTS height_cm INTEGER;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS weight_kg INTEGER;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS orientation VARCHAR(20);
ALTER TABLE ad ADD COLUMN IF NOT EXISTS bust_cm INTEGER;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS waist_cm INTEGER;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS hips_cm INTEGER;
ALTER TABLE ad ADD COLUMN IF NOT EXISTS title_en VARCHAR(70);
ALTER TABLE ad ADD COLUMN IF NOT EXISTS summary_en VARCHAR(280);
ALTER TABLE ad ADD COLUMN IF NOT EXISTS description_en VARCHAR(2000);

ALTER TABLE profile ADD COLUMN IF NOT EXISTS birth_date DATE;
ALTER TABLE profile ADD COLUMN IF NOT EXISTS birth_date_estimated BOOLEAN NOT NULL DEFAULT FALSE;

-- RF-39: age existente se convierte en birth_date aproximada (1 de enero del ano
-- correspondiente) y se marca para revision. No habia birth_date previo.
UPDATE profile
SET birth_date = CAST(CONCAT(CAST(EXTRACT(YEAR FROM CURRENT_DATE) AS INTEGER) - age, '-01-01') AS DATE),
    birth_date_estimated = TRUE
WHERE birth_date IS NULL AND age IS NOT NULL;

-- RF-37/38: copiar a ad los valores actuales del perfil antes de borrar columnas.
UPDATE ad a
SET featured_until = COALESCE(a.featured_until, p.featured_until),
    available_now_until = COALESCE(a.available_now_until, p.available_now_until),
    hair_color = COALESCE(a.hair_color, p.hair_color),
    height_cm = COALESCE(a.height_cm, p.height_cm),
    weight_kg = COALESCE(a.weight_kg, p.weight_kg),
    orientation = COALESCE(a.orientation, p.orientation),
    bust_cm = COALESCE(a.bust_cm, p.bust_cm),
    waist_cm = COALESCE(a.waist_cm, p.waist_cm),
    hips_cm = COALESCE(a.hips_cm, p.hips_cm),
    title_en = COALESCE(a.title_en, p.headline_en),
    summary_en = COALESCE(a.summary_en, p.about_short_en, p.headline_en),
    description_en = COALESCE(a.description_en, p.about_short_en)
FROM profile p
WHERE a.profile_id = p.id;

-- Toda columna legacy debe haberse copiado a ad; los campos que solo existian
-- en el perfil se eliminan a continuacion.
DROP TABLE IF EXISTS profile_services;
DROP TABLE IF EXISTS profile_modalities;
DROP TABLE IF EXISTS profile_departures;

ALTER TABLE profile DROP COLUMN IF EXISTS ad_title;
ALTER TABLE profile DROP COLUMN IF EXISTS ad_slug;
ALTER TABLE profile DROP COLUMN IF EXISTS ad_status;
ALTER TABLE profile DROP COLUMN IF EXISTS ad_published_at;
ALTER TABLE profile DROP COLUMN IF EXISTS profile_slug;
ALTER TABLE profile DROP COLUMN IF EXISTS zone_slug;
ALTER TABLE profile DROP COLUMN IF EXISTS city;
ALTER TABLE profile DROP COLUMN IF EXISTS headline;
ALTER TABLE profile DROP COLUMN IF EXISTS headline_en;
ALTER TABLE profile DROP COLUMN IF EXISTS about_short;
ALTER TABLE profile DROP COLUMN IF EXISTS about_short_en;
ALTER TABLE profile DROP COLUMN IF EXISTS about_long;
ALTER TABLE profile DROP COLUMN IF EXISTS basic_rate;
ALTER TABLE profile DROP COLUMN IF EXISTS currency;
ALTER TABLE profile DROP COLUMN IF EXISTS available_all_day;
ALTER TABLE profile DROP COLUMN IF EXISTS schedule_from;
ALTER TABLE profile DROP COLUMN IF EXISTS schedule_to;
ALTER TABLE profile DROP COLUMN IF EXISTS featured_until;
ALTER TABLE profile DROP COLUMN IF EXISTS available_now_until;
ALTER TABLE profile DROP COLUMN IF EXISTS age;
