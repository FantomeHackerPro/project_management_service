-- V7 — Module ressource : ressources de projet, affectations activité ↔ ressource,
-- exceptions de surcharge autorisées. Voir DB_MODEL.md §3.15..3.17. Colonnes techniques
-- communes : created_at/updated_at/created_by/updated_by/version/deleted_at.
--
-- Numérotation : DB_MODEL.md indique « V6__ressource.sql » à titre *indicatif*. La suite
-- séquentielle continue à V7 (V4 = audit, V5 = wbs, V6 = planification).

CREATE TABLE resource (
    id          uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id  uuid          NOT NULL REFERENCES project (id),
    type        varchar(32)   NOT NULL,
    name        varchar(200)  NOT NULL,
    capacity    numeric(10,2),
    availability jsonb,
    cost        numeric(14,2),
    calendar_id uuid          REFERENCES calendar (id),
    created_at  timestamptz   NOT NULL,
    updated_at  timestamptz   NOT NULL,
    created_by  varchar(255),
    updated_by  varchar(255),
    version     bigint        NOT NULL DEFAULT 0,
    deleted_at  timestamptz
);

CREATE INDEX idx_resource_project ON resource (project_id);
CREATE INDEX idx_resource_type ON resource (type);

CREATE TABLE resource_assignment (
    id           uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    resource_id  uuid          NOT NULL REFERENCES resource (id),
    work_item_id uuid          NOT NULL REFERENCES work_item (id),
    units        numeric(10,2) NOT NULL,
    period_start timestamptz,
    period_end   timestamptz,
    cost         numeric(14,2),
    created_at   timestamptz   NOT NULL,
    updated_at   timestamptz   NOT NULL,
    created_by   varchar(255),
    updated_by   varchar(255),
    version      bigint        NOT NULL DEFAULT 0,
    deleted_at   timestamptz,
    CONSTRAINT ck_assignment_units CHECK (units > 0),
    CONSTRAINT ck_assignment_period CHECK (
        period_end IS NULL OR period_start IS NULL OR period_end >= period_start)
);

CREATE INDEX idx_assignment_resource ON resource_assignment (resource_id);
CREATE INDEX idx_assignment_work_item ON resource_assignment (work_item_id);

-- Exception de surcharge explicitement confirmée et auditée (PMS-RES-006, CON-004).
CREATE TABLE overload_exception (
    id                   uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id           uuid        NOT NULL REFERENCES project (id),
    resource_id          uuid        NOT NULL REFERENCES resource (id),
    period_start         timestamptz NOT NULL,
    period_end           timestamptz NOT NULL,
    confirmed_by_user_id varchar(255) NOT NULL,
    reason               text,
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL,
    created_by           varchar(255),
    updated_by           varchar(255),
    version              bigint      NOT NULL DEFAULT 0,
    deleted_at           timestamptz,
    CONSTRAINT ck_overload_exception_period CHECK (period_end >= period_start)
);

CREATE INDEX idx_overload_exception_resource ON overload_exception (resource_id);
