ALTER TABLE app_settings ADD COLUMN IF NOT EXISTS last_stock_report_at timestamp(6) without time zone;
ALTER TABLE notifications ALTER COLUMN message TYPE character varying(4000);
