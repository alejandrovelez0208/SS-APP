-- HU-12: validacion de checks completos de Didit y configuracion de verificacion.
ALTER TABLE verification_request ADD COLUMN IF NOT EXISTS provider_checks VARCHAR(500);

INSERT INTO app_setting (setting_key, setting_value)
SELECT 'verification_required_checks', 'ID_DOCUMENT,PASSIVE_LIVENESS,FACE_MATCH'
WHERE NOT EXISTS (
    SELECT 1 FROM app_setting WHERE setting_key = 'verification_required_checks'
);

UPDATE legal_document
SET title = '¿Cómo verificamos?',
    version = '2026-12-28',
    active = TRUE,
    updated_at = CURRENT_TIMESTAMP,
    body = 'Cada sello de un perfil corresponde a una verificación real. No mostramos sellos genéricos: explicamos qué comprobamos y qué guardamos.

## Mayor de edad verificado
Confirmamos que la persona es mayor de edad por una de dos vías. Con estimación de edad por selfie solo otorgamos el sello si la edad estimada es de 23 años o más, para dejar margen de seguridad; si queda por debajo, pedimos la verificación completa con documento. Con verificación documental completa tomamos la edad del documento y exigimos al menos 18 años. Guardamos solo el resultado y la fecha.

## Identidad verificada
El sello de identidad verificada exige una verificación completa de identidad (Full ID) con tres comprobaciones: documento de identidad válido, prueba de vida pasiva y coincidencia facial 1:1 entre el documento y la persona. El análisis de dispositivo o red puede usarse como señal de riesgo, pero por sí solo no prueba identidad. Si el proveedor no confirma los tres checks o no podemos confirmar la mayoría de edad con el documento, no otorgamos el sello y se permite reintentar la verificación.

## Qué guardamos
El proveedor procesa el documento, la selfie y la prueba de vida. En nuestros servidores no almacenamos copias del documento ni de la selfie: solo conservamos el veredicto, el resumen de checks, la referencia del proveedor y las fechas. Los documentos temporales del proveedor se eliminan según sus plazos.

## Fotos verificadas
Nuestro equipo de moderación revisa las fotos del anuncio antes de publicarlas y marca como verificadas las que coinciden con la persona verificada.'
WHERE slug = 'como-verificamos';
