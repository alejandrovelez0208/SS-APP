-- Backfill: cuentas independientes verificadas por Didit (sin identity local)
-- heredan la verificación en su perfil.
UPDATE profile
SET verification_status = 'VERIFIED',
    verification_level = 'IDENTITY_VERIFIED'
WHERE verification_level = 'NONE'
  AND EXISTS (
      SELECT 1
      FROM account a
      JOIN verification_request r ON r.account_id = a.id_account
      WHERE a.id_account = profile.account_id
        AND a.type = 'INDEPENDENT'
        AND r.level = 'ACCOUNT'
        AND r.status = 'APPROVED'
  );
