-- V8 — Module finance : enveloppes budgétaires multiples et enregistrements de coûts.
-- Voir DB_MODEL.md §3.18..3.19. Colonnes techniques communes :
-- created_at/updated_at/created_by/updated_by/version/deleted_at.
--
-- Numérotation : DB_MODEL.md indique « V7__finance.sql » à titre *indicatif*. La suite
-- séquentielle continue à V8 (V4 = audit, V5 = wbs, V6 = planification, V7 = ressource).

CREATE TABLE budget (
    id           uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id   uuid          NOT NULL REFERENCES project (id),
    type         varchar(32)   NOT NULL,
    currency     varchar(3)    NOT NULL,
    amount       numeric(18,2) NOT NULL,
    period_start date,
    period_end   date,
    created_at   timestamptz   NOT NULL,
    updated_at   timestamptz   NOT NULL,
    created_by   varchar(255),
    updated_by   varchar(255),
    version      bigint        NOT NULL DEFAULT 0,
    deleted_at   timestamptz,
    CONSTRAINT ck_budget_amount CHECK (amount >= 0),
    CONSTRAINT ck_budget_period CHECK (
        period_end IS NULL OR period_start IS NULL OR period_end >= period_start)
);

-- Budgets multiples par projet (PMS-FIN-001) : aucun caractère unique sur (project_id, type).
CREATE INDEX idx_budget_project ON budget (project_id);
CREATE INDEX idx_budget_type ON budget (type);

CREATE TABLE cost_record (
    id           uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id   uuid          NOT NULL REFERENCES project (id),
    work_item_id uuid          REFERENCES work_item (id),
    resource_id  uuid          REFERENCES resource (id),
    category     varchar(64)   NOT NULL,
    amount       numeric(18,2) NOT NULL,
    planned      boolean       NOT NULL,
    record_date  date          NOT NULL,
    currency     varchar(3)    NOT NULL,
    source       varchar(64),
    created_at   timestamptz   NOT NULL,
    updated_at   timestamptz   NOT NULL,
    created_by   varchar(255),
    updated_by   varchar(255),
    version      bigint        NOT NULL DEFAULT 0,
    deleted_at   timestamptz,
    CONSTRAINT ck_cost_amount CHECK (amount >= 0)
);

CREATE INDEX idx_cost_project ON cost_record (project_id);
CREATE INDEX idx_cost_category ON cost_record (category);
CREATE INDEX idx_cost_date ON cost_record (record_date);
