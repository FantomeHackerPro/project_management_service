-- V4 — Module audit : journal des opérations sensibles.
-- Table APPEND-ONLY : seules les colonnes techniques created_at (+ id) sont présentes —
-- pas d'updated_at/version/deleted_at.

CREATE TABLE audit_record (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id   varchar(255) NOT NULL,
    action          varchar(64)  NOT NULL,
    resource_type   varchar(64)  NOT NULL,
    resource_id     varchar(64),
    organization_id uuid,
    project_id      uuid,
    correlation_id  varchar(64),
    change_summary  jsonb,
    occurred_at     timestamptz  NOT NULL,
    created_at      timestamptz  NOT NULL
);

CREATE INDEX idx_audit_actor ON audit_record (actor_user_id);
CREATE INDEX idx_audit_resource ON audit_record (resource_type, resource_id);
CREATE INDEX idx_audit_occurred ON audit_record (occurred_at);
-- Index de la lecture par projet (GET /api/v1/projects/{projectId}/audit).
CREATE INDEX idx_audit_project ON audit_record (project_id);
