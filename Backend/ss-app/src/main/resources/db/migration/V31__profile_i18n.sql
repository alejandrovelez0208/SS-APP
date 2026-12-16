-- RF-20: campos de texto libre en ingles para el detalle publico.
ALTER TABLE profile ADD COLUMN IF NOT EXISTS headline_en VARCHAR(80);
ALTER TABLE profile ADD COLUMN IF NOT EXISTS about_short_en VARCHAR(280);
