-- P0-6: dejar de persistir documentos de identidad.
-- Los documentos existentes quedan marcados para purga inmediata por el job de retención.
UPDATE verification_document SET purge_after = CURRENT_TIMESTAMP WHERE purge_after IS NULL OR purge_after > CURRENT_TIMESTAMP;
