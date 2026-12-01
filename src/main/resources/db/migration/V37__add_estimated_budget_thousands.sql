-- El presupuesto estimado pasa de rangos a un valor específico en miles de pesos.
ALTER TABLE projects
    ADD COLUMN estimated_budget_thousands NUMERIC(14, 2);

-- Conserva los rangos anteriores usando su punto medio, expresado en miles.
UPDATE projects
SET estimated_budget_thousands = CASE budget_range
    WHEN 'UNDER_50M' THEN 25000
    WHEN 'FROM_50M_TO_100M' THEN 75000
    WHEN 'FROM_100M_TO_250M' THEN 175000
    WHEN 'FROM_250M_TO_500M' THEN 375000
    WHEN 'OVER_500M' THEN 600000
END
WHERE budget_range IS NOT NULL;
