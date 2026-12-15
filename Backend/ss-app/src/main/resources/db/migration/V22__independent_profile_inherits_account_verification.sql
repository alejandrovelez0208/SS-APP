-- Heredar la verificación de cuenta en el perfil de cuentas independientes.
UPDATE profile
SET verification_status = 'VERIFIED',
    verification_level = 'IDENTITY_VERIFIED',
    owner_identity_id = (SELECT a.identity_id FROM account a WHERE a.id_account = profile.account_id)
WHERE verification_level = 'NONE'
  AND EXISTS (
      SELECT 1 FROM account a
      WHERE a.id_account = profile.account_id
        AND a.type = 'INDEPENDENT'
        AND a.identity_id IS NOT NULL
  );
