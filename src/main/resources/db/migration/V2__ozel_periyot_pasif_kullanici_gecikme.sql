-- Mevcut veritabanlarında bir kısmı ddl-auto=update ile eklenmiş olabilir; bu yüzden IF [NOT] EXISTS kullanılır.
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_period_check;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS period_interval integer;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS period_unit character varying(10);
ALTER TABLE projects ADD COLUMN IF NOT EXISTS next_project_id bigint;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS overdue_notified_at timestamp(6) without time zone;
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_active boolean NOT NULL DEFAULT true;

CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications (user_id, insert_date_time DESC);
CREATE INDEX IF NOT EXISTS idx_projects_assigned_user ON projects (assigned_user_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_product ON stock_movements (product_type_id);
