-- Configuracion del sitio, contenido legal/editorial, opciones y planes editables desde admin.

CREATE TABLE app_setting (
    setting_key   VARCHAR(120) PRIMARY KEY,
    setting_value TEXT,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE legal_document (
    slug       VARCHAR(80) PRIMARY KEY,
    title      VARCHAR(200) NOT NULL,
    body       TEXT NOT NULL,
    version    VARCHAR(80) NOT NULL,
    active     BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ad_description_template (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(160) NOT NULL,
    summary     VARCHAR(300) NOT NULL,
    description TEXT NOT NULL,
    sort_order  INT NOT NULL DEFAULT 0,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE boost_option (
    id         BIGSERIAL PRIMARY KEY,
    days       INT NOT NULL UNIQUE,
    credits    INT NOT NULL,
    label      VARCHAR(160) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    active     BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE app_option (
    id           BIGSERIAL PRIMARY KEY,
    group_code   VARCHAR(60) NOT NULL,
    option_value VARCHAR(80) NOT NULL,
    label        VARCHAR(160) NOT NULL,
    description  VARCHAR(500),
    image_url    VARCHAR(300),
    icon         VARCHAR(80),
    sort_order   INT NOT NULL DEFAULT 0,
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_app_option_group_value UNIQUE (group_code, option_value)
);

ALTER TABLE plan ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE plan ADD COLUMN cta_label VARCHAR(80);
ALTER TABLE plan ADD COLUMN cta_route VARCHAR(120);

INSERT INTO app_setting (setting_key, setting_value) VALUES
('brand_name', 'SweetScort'),
('brand_logo_text', 'WEETSCORT'),
('brand_logo_url', '/logo.png'),
('support_whatsapp', ''),
('default_currency', 'COP'),
('default_country', 'Colombia'),
('default_phone_code', '+57'),
('default_schedule_from', '09:00'),
('default_schedule_to', '21:00'),
('default_min_rate', '50000'),
('default_orientation', 'HETEROSEXUAL'),
('default_city_hint', 'Medellín'),
('directory_eyebrow', 'Verified directory'),
('directory_title', 'Discover profiles near you'),
('directory_description', 'Explore independent and agency profiles. Filter by city, service and modality to find exactly what you are looking for.'),
('directory_verified_badge', 'Verified only'),
('directory_updated_badge', 'Updated daily'),
('zone_eyebrow', 'Zona verificada'),
('zone_title_template', 'Acompañantes verificadas en {zone}'),
('zone_verified_badge', 'Solo verificados'),
('zone_notice', 'Estamos incorporando perfiles verificados en esta zona. Vuelve pronto.'),
('zone_new_label', 'Nuevo'),
('catalog_new_threshold', '5'),
('catalog_index_threshold', '5'),
('analytics_period_days', '30'),
('clean_history_months', '12'),
('benchmark_min_profiles', '3'),
('guarantee_enabled', 'true'),
('guarantee_min_contacts', '10'),
('guarantee_period_days', '30'),
('guarantee_credits', '3'),
('verification_age_pass_min', '23'),
('verification_consent_version', 'v1'),
('terms_version', '2026-12-04'),
('payment_methods', 'Nequi, Bancolombia'),
('payment_instructions', 'Transfiere a Nequi o Bancolombia y adjunta el comprobante. Un administrador lo revisa y abona los créditos a tu saldo.'),
('age_gate_leave_url', 'https://www.google.com'),
('minimum_age', '18'),
('ad_editor_placeholder', 'Ej. Acompañante en El Poblado'),
('whatsapp_message_template', 'Hola, vi tu perfil en {brand}, ¿estás disponible?'),
('whatsapp_weekly_template', 'Resumen semanal de {brand}: {views} vistas y {clicks} clics en tus anuncios. Baja: {unsubscribe}');

INSERT INTO legal_document (slug, title, body, version, active) VALUES
('terms', 'Terms of Service', 'SweetScort is an adults-only directory. By using the platform you confirm that you are at least 18 years old and legally allowed to view adult content. Profiles must be accurate, consensual and compliant with applicable law. The platform may remove content that is illegal, misleading, abusive or violates moderation policies. Paid plans, featured placements and verification are subject to availability and may be updated. This text is a product draft and must be reviewed by legal counsel before production use.', '2026-12-04', TRUE),
('privacy', 'Privacy Policy', 'We collect the information needed to create and manage accounts, publish profiles, verify identity and process payments. We do not sell personal data. Sensitive verification documents should be stored only as long as necessary and deleted after review. You may request access, correction or deletion of your data through account settings or support. This text is a product draft and must be reviewed by legal counsel before production use.', '2026-12-04', TRUE),
('como-verificamos', '¿Cómo verificamos?', 'Cada sello del perfil corresponde a una verificación real. No mostramos un sello genérico: explicamos qué comprobamos y cuándo.

## Mayor de edad verificado
Confirmamos que la persona tiene al menos 18 años mediante una estimación de edad con selfie o una verificación de documento. Guardamos solo el resultado y la fecha.

## Identidad verificada
El documento y la prueba de vida se procesan con nuestro proveedor de identidad. En nuestros servidores solo queda el veredicto, la referencia del proveedor y las fechas; no almacenamos tu documento ni tu selfie.

## Fotos verificadas
Nuestro equipo de moderación revisa las fotos del anuncio antes de publicarlas y marca como verificadas las que coinciden con la persona verificada.', 'v1', TRUE);

INSERT INTO ad_description_template (title, summary, description, sort_order, active) VALUES
('Atención personalizada', 'Atención personalizada y discreción en un ambiente cómodo.', 'Comparto momentos con personas que buscan una experiencia agradable y sin prisas. Escríbeme para coordinar horario, lugar y detalles.', 1, TRUE),
('Cenas y eventos', 'Acompañamiento para cenas, eventos y planes especiales.', 'Te acompaño a cenas, eventos o planes fuera de casa con buena conversación y presencia. Cuéntame qué necesitas y lo organizamos.', 2, TRUE),
('Visitas con cita previa', 'Disponible para visitas y encuentros con cita previa.', 'Atiendo con cita previa en mi zona. Revisa mis servicios y modalidades, y escríbeme para confirmar disponibilidad y tarifa.', 3, TRUE);

INSERT INTO boost_option (days, credits, label, sort_order, active) VALUES
(7, 1, '7 days', 1, TRUE),
(30, 3, '30 days', 2, TRUE);

UPDATE plan SET featured = TRUE, cta_label = 'Elegir plan', cta_route = '/panel/anuncios' WHERE code = 'PRO';
UPDATE plan SET
    features = 'Edad verificada, sin análisis ni boosts incluidos (puedes comprar créditos con packs)',
    featured = FALSE,
    cta_label = 'Empezar gratis',
    cta_route = '/signup'
WHERE code = 'FREE';
UPDATE plan SET
    features = 'Sello de identidad, prioridad en rotación, garantía de contactos'
WHERE code = 'PRO';
UPDATE plan SET
    features = 'Panel de agencia',
    cta_label = 'Elegir plan',
    cta_route = '/panel/anuncios'
WHERE code = 'AGENCY_3';
UPDATE plan SET
    features = 'Soporte prioritario',
    cta_label = 'Elegir plan',
    cta_route = '/panel/anuncios'
WHERE code = 'AGENCY_8';

INSERT INTO app_option (group_code, option_value, label, description, image_url, icon, sort_order, active) VALUES
('GENDER', 'MALE', 'Man', NULL, NULL, 'male', 1, TRUE),
('GENDER', 'FEMALE', 'Woman', NULL, NULL, 'female', 2, TRUE),
('GENDER', 'NON_BINARY', 'Non-binary', NULL, NULL, 'transgender', 3, TRUE),
('GENDER', 'OTHER', 'Other', NULL, NULL, NULL, 4, TRUE),
('ORIENTATION', 'HETEROSEXUAL', 'Heterosexual', NULL, NULL, NULL, 1, TRUE),
('ORIENTATION', 'HOMOSEXUAL', 'Homosexual', NULL, NULL, NULL, 2, TRUE),
('ORIENTATION', 'BISEXUAL', 'Bisexual', NULL, NULL, NULL, 3, TRUE),
('ORIENTATION', 'ASEXUAL', 'Asexual', NULL, NULL, NULL, 4, TRUE),
('ORIENTATION', 'PANSEXUAL', 'Pansexual', NULL, NULL, NULL, 5, TRUE),
('ORIENTATION', 'QUEER', 'Queer', NULL, NULL, NULL, 6, TRUE),
('ORIENTATION', 'QUESTIONING', 'Questioning', NULL, NULL, NULL, 7, TRUE),
('ORIENTATION', 'OTHER', 'Other', NULL, NULL, NULL, 8, TRUE),
('HAIR_COLOR', 'Black', 'Black', NULL, NULL, NULL, 1, TRUE),
('HAIR_COLOR', 'Brown', 'Brown', NULL, NULL, NULL, 2, TRUE),
('HAIR_COLOR', 'Blonde', 'Blonde', NULL, NULL, NULL, 3, TRUE),
('HAIR_COLOR', 'Red', 'Red', NULL, NULL, NULL, 4, TRUE),
('HAIR_COLOR', 'Auburn', 'Auburn', NULL, NULL, NULL, 5, TRUE),
('HAIR_COLOR', 'Gray / Silver', 'Gray / Silver', NULL, NULL, NULL, 6, TRUE),
('HAIR_COLOR', 'White', 'White', NULL, NULL, NULL, 7, TRUE),
('HAIR_COLOR', 'Other', 'Other', NULL, NULL, NULL, 8, TRUE),
('DOCUMENT_TYPE', 'CEDULA_CIUDADANIA', 'Cédula de ciudadanía', NULL, NULL, NULL, 1, TRUE),
('DOCUMENT_TYPE', 'CEDULA_EXTRANJERIA', 'Cédula de extranjería', NULL, NULL, NULL, 2, TRUE),
('DOCUMENT_TYPE', 'PASAPORTE', 'Pasaporte', NULL, NULL, NULL, 3, TRUE),
('MEMBER_PREFERENCE', 'MAN', 'Man', NULL, NULL, NULL, 1, TRUE),
('MEMBER_PREFERENCE', 'WOMAN', 'Woman', NULL, NULL, NULL, 2, TRUE),
('MEMBER_PREFERENCE', 'EVERYONE', 'Everyone', NULL, NULL, NULL, 3, TRUE),
('PROFILE_TYPE', 'independent', 'Independent', 'I want to publish my own profile.', '/woman.png', 'type-escort', 1, TRUE),
('PROFILE_TYPE', 'agency', 'Studio', 'I manage several profiles.', '/woman.png', 'type-member', 2, TRUE),
('PROFILE_TYPE', 'member', 'Member', 'I am a member looking for escorts.', '/man.png', 'type-member', 3, FALSE);
