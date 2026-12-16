-- RF-11: autorizacion explicita para resumen semanal por WhatsApp.
ALTER TABLE account ADD COLUMN IF NOT EXISTS weekly_summary_whatsapp_opt_in BOOLEAN NOT NULL DEFAULT FALSE;
