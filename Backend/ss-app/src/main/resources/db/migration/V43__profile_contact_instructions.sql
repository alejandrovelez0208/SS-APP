-- Instrucciones de contacto visibles en el perfil publico (por ejemplo llamadas, SMS o horarios).
ALTER TABLE profile ADD COLUMN IF NOT EXISTS contact_instructions VARCHAR(300);
