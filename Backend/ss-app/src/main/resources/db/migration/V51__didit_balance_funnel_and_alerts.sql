-- HU-13/15/16: saldo Didit, embudo configurable y avisos al operador.
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'didit_balance_checks', '0' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'didit_balance_checks');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'didit_credit_expires_at', '' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'didit_credit_expires_at');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'didit_last_failure_at', '' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'didit_last_failure_at');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'didit_last_failure_message', '' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'didit_last_failure_message');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'admin_alert_email', '' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'admin_alert_email');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'admin_alert_whatsapp', '' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'admin_alert_whatsapp');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'admin_digest_frequency', '08:00,20:00' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'admin_digest_frequency');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'admin_alert_pending_order_hours', '4' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'admin_alert_pending_order_hours');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'admin_alert_low_balance_checks', '5' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'admin_alert_low_balance_checks');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'admin_alert_webhook_failures', '3' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'admin_alert_webhook_failures');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'funnel_alert_threshold', '0.40' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'funnel_alert_threshold');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'onboarding_paused_days', '14' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'onboarding_paused_days');
