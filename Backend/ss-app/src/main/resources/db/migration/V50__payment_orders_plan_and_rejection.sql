-- HU-14: ordenes de pago de planes, motivo de rechazo y periodo.
ALTER TABLE payment_order ALTER COLUMN pack_id DROP NOT NULL;

ALTER TABLE payment_order ADD COLUMN IF NOT EXISTS order_type VARCHAR(20) NOT NULL DEFAULT 'CREDIT_PACK';

ALTER TABLE payment_order ADD COLUMN IF NOT EXISTS plan_code VARCHAR(40);

ALTER TABLE payment_order ADD COLUMN IF NOT EXISTS period_months INTEGER NOT NULL DEFAULT 1;

ALTER TABLE payment_order ADD COLUMN IF NOT EXISTS rejection_reason VARCHAR(500);
