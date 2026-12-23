-- Lanzamiento inicial: solo El Poblado visible. Las demas zonas quedan guardadas
-- y se pueden activar despues desde Admin > Zonas / Barrios.
UPDATE zone
SET active = CASE WHEN slug = 'el-poblado' THEN TRUE ELSE FALSE END;
