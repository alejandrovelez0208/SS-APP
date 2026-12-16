-- RF-36: planes y textos de precios definitivos.
-- `max_profiles` representa el limite de anuncios activos por plan.
UPDATE plan
SET price_cop = 0,
    max_profiles = 3,
    included_boosts = 0,
    max_photos = 3,
    analytics = FALSE,
    features = '3 anuncios activos, 3 fotos, edad verificada, sin analítica ni boosts incluidos (puedes comprar créditos con packs)'
WHERE code = 'FREE';

UPDATE plan
SET price_cop = 69000,
    max_profiles = 3,
    included_boosts = 2,
    max_photos = 12,
    analytics = TRUE,
    features = '3 anuncios activos, 12 fotos, analítica, 2 boosts/mes, sello de identidad, prioridad en rotación, garantía de contactos'
WHERE code = 'PRO';

UPDATE plan
SET price_cop = 149000,
    max_profiles = 6,
    included_boosts = 4,
    max_photos = 12,
    analytics = TRUE,
    features = '6 anuncios activos, 4 boosts/mes, panel de agencia'
WHERE code = 'AGENCY_3';

UPDATE plan
SET price_cop = 299000,
    max_profiles = 12,
    included_boosts = 12,
    max_photos = 12,
    analytics = TRUE,
    features = '12 anuncios activos, 12 boosts/mes, soporte prioritario'
WHERE code = 'AGENCY_8';
