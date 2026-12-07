-- Gastos del proyecto no asociados a un material (mano de obra, servicios, etc.).
CREATE TABLE IF NOT EXISTS inventory_expenses (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    description VARCHAR(200) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    date DATE NOT NULL,
    category VARCHAR(120),
    notes VARCHAR(2000),
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    idempotency_key VARCHAR(120),
    CONSTRAINT ck_inventory_expense_amount_positive CHECK (amount > 0)
);

CREATE INDEX IF NOT EXISTS idx_inventory_expenses_tenant_project
    ON inventory_expenses(tenant_id, project_id, date DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_inventory_expenses_idempotency
    ON inventory_expenses(tenant_id, project_id, created_by, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

-- Entradas de dinero del proyecto (ingresos).
CREATE TABLE IF NOT EXISTS inventory_incomes (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    description VARCHAR(200) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    date DATE NOT NULL,
    category VARCHAR(120),
    notes VARCHAR(2000),
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    idempotency_key VARCHAR(120),
    CONSTRAINT ck_inventory_income_amount_positive CHECK (amount > 0)
);

CREATE INDEX IF NOT EXISTS idx_inventory_incomes_tenant_project
    ON inventory_incomes(tenant_id, project_id, date DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_inventory_incomes_idempotency
    ON inventory_incomes(tenant_id, project_id, created_by, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
