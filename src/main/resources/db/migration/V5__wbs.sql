-- V5 — Module wbs : éléments WBS (activités/tâches/sous-tâches) et jalons.
-- Voir DB_MODEL.md §3.7..3.8. Colonnes techniques communes : created_at/updated_at/
-- created_by/updated_by/version/deleted_at.
--
-- Numérotation : DB_MODEL.md indique « V4__wbs.sql » à titre *indicatif* ; le module `audit`
-- (Lot 2) a retenu V4, la suite séquentielle continue donc à V5 pour `wbs`.

CREATE TABLE work_item (
    id            uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id    uuid          NOT NULL REFERENCES project (id),
    parent_id     uuid          REFERENCES work_item (id),
    type          varchar(32)   NOT NULL,
    name          varchar(200)  NOT NULL,
    description   text,
    duration      numeric(10,2),
    planned_start timestamptz,
    planned_end   timestamptz,
    status        varchar(32)   NOT NULL,
    sort_order    int           NOT NULL,
    created_at    timestamptz   NOT NULL,
    updated_at    timestamptz   NOT NULL,
    created_by    varchar(255),
    updated_by    varchar(255),
    version       bigint        NOT NULL DEFAULT 0,
    deleted_at    timestamptz,
    CONSTRAINT ck_work_item_parent_not_self CHECK (parent_id IS NULL OR parent_id <> id),
    CONSTRAINT ck_work_item_duration CHECK (duration IS NULL OR duration >= 0)
);

CREATE INDEX idx_work_item_project ON work_item (project_id);
CREATE INDEX idx_work_item_parent ON work_item (parent_id);
CREATE INDEX idx_work_item_order ON work_item (project_id, parent_id, sort_order);

CREATE TABLE milestone (
    id           uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id   uuid          NOT NULL REFERENCES project (id),
    work_item_id uuid          REFERENCES work_item (id),
    name         varchar(200)  NOT NULL,
    date         timestamptz   NOT NULL,
    created_at   timestamptz   NOT NULL,
    updated_at   timestamptz   NOT NULL,
    created_by   varchar(255),
    updated_by   varchar(255),
    version      bigint        NOT NULL DEFAULT 0,
    deleted_at   timestamptz
);

CREATE INDEX idx_milestone_project ON milestone (project_id);
CREATE INDEX idx_milestone_work_item ON milestone (work_item_id);
