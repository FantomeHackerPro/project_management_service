-- V3 — Module projet : projets et adhésions projet.
-- Voir DB_MODEL.md §3.5..3.6. Colonnes techniques communes : created_at/updated_at/
-- created_by/updated_by/version/deleted_at.

CREATE TABLE project (
    id               uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id  uuid         NOT NULL REFERENCES organization (id),
    creator_user_id  varchar(255) NOT NULL,
    name             varchar(200) NOT NULL,
    description      text,
    status           varchar(32)  NOT NULL,
    start_date       date,
    end_date         date,
    settings         jsonb,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    created_by       varchar(255),
    updated_by       varchar(255),
    version          bigint       NOT NULL DEFAULT 0,
    deleted_at       timestamptz,
    CONSTRAINT ck_project_dates CHECK (
        start_date IS NULL OR end_date IS NULL OR end_date >= start_date
    )
);

CREATE INDEX idx_project_org ON project (organization_id);
CREATE INDEX idx_project_status ON project (status);
CREATE INDEX idx_project_creator ON project (creator_user_id);

CREATE TABLE project_membership (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id  uuid         NOT NULL REFERENCES project (id),
    user_id     varchar(255) NOT NULL,
    role        varchar(64),
    status      varchar(32)  NOT NULL,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    created_by  varchar(255),
    updated_by  varchar(255),
    version     bigint       NOT NULL DEFAULT 0,
    deleted_at  timestamptz
);

CREATE INDEX idx_project_membership_project ON project_membership (project_id);
CREATE INDEX idx_project_membership_user ON project_membership (user_id);
CREATE UNIQUE INDEX uq_project_membership ON project_membership (project_id, user_id);
