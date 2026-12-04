-- Permitir cuentas MEMBER en bases existentes.
ALTER TABLE account DROP CONSTRAINT IF EXISTS account_type_check;
ALTER TABLE account ADD CONSTRAINT account_type_check
    CHECK (type IN ('INDEPENDENT', 'AGENCY', 'MEMBER', 'ADMIN'));
