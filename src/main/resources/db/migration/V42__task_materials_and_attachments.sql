-- Vincula consumos de inventario a tareas y agrega adjuntos de tarea en S3.

ALTER TABLE inventory_consumptions
    ADD COLUMN IF NOT EXISTS task_id UUID;

CREATE INDEX IF NOT EXISTS idx_inventory_consumptions_task
    ON inventory_consumptions(task_id, created_at DESC);

CREATE TABLE IF NOT EXISTS task_attachments (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    object_key VARCHAR(1024) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    uploaded_by UUID NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_task_attachments_tenant_task
    ON task_attachments(tenant_id, task_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_task_attachments_tenant_project
    ON task_attachments(tenant_id, project_id);
