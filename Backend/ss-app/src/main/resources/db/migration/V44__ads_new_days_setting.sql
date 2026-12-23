-- Dias de la etiqueta "Nueva" en el catalogo publico, editable desde admin.
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'ads_new_days', '7'
WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'ads_new_days');
