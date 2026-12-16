-- RF-11: resumen semanal con opt-in y baja de un clic.
ALTER TABLE account ADD COLUMN IF NOT EXISTS weekly_summary_opt_in BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE account ADD COLUMN IF NOT EXISTS weekly_unsubscribe_token VARCHAR(64);

CREATE UNIQUE INDEX IF NOT EXISTS uk_account_weekly_unsubscribe_token
    ON account (weekly_unsubscribe_token);
