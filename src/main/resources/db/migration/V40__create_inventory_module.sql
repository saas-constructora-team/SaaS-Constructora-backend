-- Presupuesto aprobado exacto del proyecto. Independiente del presupuesto estimado.
ALTER TABLE projects
    ADD COLUMN IF NOT EXISTS approved_budget NUMERIC(19, 2),
    ADD COLUMN IF NOT EXISTS budget_currency VARCHAR(3) NOT NULL DEFAULT 'COP';

-- Permisos de inventario y presupuesto en membresías.
ALTER TABLE memberships
    ADD COLUMN IF NOT EXISTS can_view_inventory BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS can_view_inventory_costs BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS can_manage_inventory_purchases BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS can_register_inventory_consumption BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS can_reverse_inventory_purchases BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS can_manage_project_budget BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS inventory_materials (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    category VARCHAR(120),
    unit VARCHAR(50) NOT NULL,
    available_quantity NUMERIC(19, 4) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inventory_material_project_name UNIQUE (project_id, name)
);

CREATE INDEX IF NOT EXISTS idx_inventory_materials_tenant_project
    ON inventory_materials(tenant_id, project_id);

CREATE TABLE IF NOT EXISTS inventory_purchases (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    material_id UUID NOT NULL REFERENCES inventory_materials(id) ON DELETE CASCADE,
    quantity NUMERIC(19, 4) NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    total NUMERIC(19, 2) NOT NULL,
    purchase_date DATE NOT NULL,
    notes VARCHAR(2000),
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status VARCHAR(30) NOT NULL,
    reversal_reason VARCHAR(2000),
    reversed_by UUID,
    reversed_at TIMESTAMPTZ,
    idempotency_key VARCHAR(120),
    CONSTRAINT ck_inventory_purchase_quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_inventory_purchase_unit_price_non_negative CHECK (unit_price >= 0),
    CONSTRAINT ck_inventory_purchase_total_non_negative CHECK (total >= 0)
);

CREATE INDEX IF NOT EXISTS idx_inventory_purchases_tenant_project
    ON inventory_purchases(tenant_id, project_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inventory_purchases_material
    ON inventory_purchases(material_id, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_inventory_purchases_idempotency
    ON inventory_purchases(tenant_id, project_id, created_by, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS inventory_consumptions (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    material_id UUID NOT NULL REFERENCES inventory_materials(id) ON DELETE CASCADE,
    quantity NUMERIC(19, 4) NOT NULL,
    reason VARCHAR(2000) NOT NULL,
    stage_id UUID,
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    idempotency_key VARCHAR(120),
    CONSTRAINT ck_inventory_consumption_quantity_positive CHECK (quantity > 0)
);

CREATE INDEX IF NOT EXISTS idx_inventory_consumptions_tenant_project
    ON inventory_consumptions(tenant_id, project_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inventory_consumptions_material
    ON inventory_consumptions(material_id, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_inventory_consumptions_idempotency
    ON inventory_consumptions(tenant_id, project_id, created_by, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS inventory_movements (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    material_id UUID NOT NULL REFERENCES inventory_materials(id) ON DELETE CASCADE,
    type VARCHAR(30) NOT NULL,
    quantity NUMERIC(19, 4) NOT NULL,
    unit_price NUMERIC(19, 2),
    total NUMERIC(19, 2),
    responsible_user_id UUID NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    purchase_id UUID REFERENCES inventory_purchases(id) ON DELETE SET NULL,
    consumption_id UUID REFERENCES inventory_consumptions(id) ON DELETE SET NULL,
    notes VARCHAR(2000)
);

CREATE INDEX IF NOT EXISTS idx_inventory_movements_tenant_project
    ON inventory_movements(tenant_id, project_id, occurred_at DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_material
    ON inventory_movements(material_id, occurred_at DESC, id DESC);
