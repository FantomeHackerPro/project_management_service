-- V4 — Module audit : journal des opérations sensibles (CON-005, PMS §11).
-- Voir DB_MODEL.md §3.21 (audit_record). Table APPEND-ONLY : seules les colonnes
-- techniques created_at (+ id) sont présentes — pas d'updated_at/version/deleted_at.
--
-- Numérotation : DB_MODEL.md indique « V9__audit.sql » à titre *indicatif*. Les migrations
-- sont ici numérotées séquentiellement dans l'ordre de construction des modules (V4) afin de
-- garantir une suite strictement croissante et d'éviter tout « out of order » lors de l'ajout
-- ultérieur des modules restants.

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
-- Index de la lecture par projet (GET /api/v1/projects/{projectId}/audit) — BP-025.
CREATE INDEX idx_audit_project ON audit_record (project_id);
