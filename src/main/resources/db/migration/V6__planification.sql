-- V6 — Module planification : dépendances, calendriers (+ exceptions), contraintes de dates,
-- baselines (+ items figés). Voir DB_MODEL.md §3.9..3.14. Colonnes techniques communes :
-- created_at/updated_at/created_by/updated_by/version/deleted_at.
--
-- Numérotation : DB_MODEL.md indique « V5__planification.sql » à titre *indicatif*. La suite
-- séquentielle continue à V6 (V4 = audit, V5 = wbs).
--
-- Écart de nommage assumé : la table est nommée `date_constraint` (et non `constraint`) car
-- `CONSTRAINT` est un mot réservé SQL PostgreSQL, impossible à créer sans guillemets ; le nom
-- `date_constraint` reflète la « contrainte de dates » (DB_MODEL.md §3.12).

CREATE TABLE dependency (
    id             uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id     uuid          NOT NULL REFERENCES project (id),
    predecessor_id uuid          NOT NULL REFERENCES work_item (id),
    successor_id   uuid          NOT NULL REFERENCES work_item (id),
    type           varchar(2)    NOT NULL,
    lag            numeric(10,2) NOT NULL DEFAULT 0,
    created_at     timestamptz   NOT NULL,
    updated_at     timestamptz   NOT NULL,
    created_by     varchar(255),
    updated_by     varchar(255),
    version        bigint        NOT NULL DEFAULT 0,
    deleted_at     timestamptz,
    CONSTRAINT ck_dependency_distinct CHECK (predecessor_id <> successor_id)
);

-- UNIQUE partielle : une même arête peut être recréée après suppression logique.
-- Les cycles de dépendances sont interdits et vérifiés applicativement (CON-004).
CREATE UNIQUE INDEX uq_dependency_edge
    ON dependency (predecessor_id, successor_id, type)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_dependency_project ON dependency (project_id);
CREATE INDEX idx_dependency_pred ON dependency (predecessor_id);
CREATE INDEX idx_dependency_succ ON dependency (successor_id);

CREATE TABLE calendar (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id    uuid         NOT NULL REFERENCES project (id),
    scope         varchar(32)  NOT NULL,
    scope_ref_id  uuid,
    timezone      varchar(64)  NOT NULL,
    working_rules jsonb,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    created_by    varchar(255),
    updated_by    varchar(255),
    version       bigint       NOT NULL DEFAULT 0,
    deleted_at    timestamptz
);

CREATE INDEX idx_calendar_project ON calendar (project_id);
CREATE INDEX idx_calendar_scope ON calendar (project_id, scope);

CREATE TABLE calendar_exception (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    calendar_id  uuid        NOT NULL REFERENCES calendar (id),
    period_start timestamptz NOT NULL,
    period_end   timestamptz NOT NULL,
    type         varchar(32) NOT NULL,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    created_by   varchar(255),
    updated_by   varchar(255),
    version      bigint      NOT NULL DEFAULT 0,
    deleted_at   timestamptz,
    CONSTRAINT ck_calendar_exception_period CHECK (period_end >= period_start)
);

CREATE INDEX idx_calendar_exception_calendar ON calendar_exception (calendar_id);

CREATE TABLE date_constraint (
    id              uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id      uuid        NOT NULL REFERENCES project (id),
    work_item_id    uuid        NOT NULL REFERENCES work_item (id),
    type            varchar(32) NOT NULL,
    constraint_date timestamptz NOT NULL,
    parameters      jsonb,
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    created_by      varchar(255),
    updated_by      varchar(255),
    version         bigint      NOT NULL DEFAULT 0,
    deleted_at      timestamptz
);

CREATE INDEX idx_constraint_work_item ON date_constraint (work_item_id);
CREATE INDEX idx_constraint_project ON date_constraint (project_id);

CREATE TABLE baseline (
    id             uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id     uuid        NOT NULL REFERENCES project (id),
    version_label  varchar(64) NOT NULL,
    reference_date timestamptz NOT NULL,
    author_user_id varchar(255) NOT NULL,
    status         varchar(32) NOT NULL,
    created_at     timestamptz NOT NULL,
    updated_at     timestamptz NOT NULL,
    created_by     varchar(255),
    updated_by     varchar(255),
    version        bigint      NOT NULL DEFAULT 0,
    deleted_at     timestamptz
);

-- Plusieurs baselines approuvées possibles (CON-004) ; l'unicité ne porte que sur le libellé.
CREATE UNIQUE INDEX uq_baseline_label
    ON baseline (project_id, version_label)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_baseline_project ON baseline (project_id);
CREATE INDEX idx_baseline_status ON baseline (status);

CREATE TABLE baseline_item (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    baseline_id  uuid        NOT NULL REFERENCES baseline (id),
    work_item_id uuid        NOT NULL REFERENCES work_item (id),
    frozen_data  jsonb       NOT NULL,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    created_by   varchar(255),
    updated_by   varchar(255),
    version      bigint      NOT NULL DEFAULT 0,
    deleted_at   timestamptz
);

CREATE INDEX idx_baseline_item_baseline ON baseline_item (baseline_id);
