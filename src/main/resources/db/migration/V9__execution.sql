-- V9 — Module execution : mise à jour d'avancement / exécution. Voir DB_MODEL.md §3.20.
-- Colonnes techniques communes : created_at/updated_at/created_by/updated_by/version/deleted_at.
--
-- Numérotation : DB_MODEL.md indique « V8__execution.sql » à titre *indicatif*. La suite
-- séquentielle continue à V9 (V8 = finance). **Numérotation = ordre de construction**.
--
-- Règles : données RÉELLES distinctes des planifiées (CON-004), historique conservé
-- (PMS-EXEC-004). Aucune notion de simulation (CON-006).

CREATE TABLE execution_update (
    id             uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    work_item_id   uuid          NOT NULL REFERENCES work_item (id),
    progress       numeric(5,2)  NOT NULL,
    status         varchar(32)   NOT NULL,
    actual_start   timestamptz,
    actual_end     timestamptz,
    author_user_id varchar(255)  NOT NULL,
    created_at     timestamptz   NOT NULL,
    updated_at     timestamptz   NOT NULL,
    created_by     varchar(255),
    updated_by     varchar(255),
    version        bigint        NOT NULL DEFAULT 0,
    deleted_at     timestamptz,
    CONSTRAINT ck_execution_progress CHECK (progress >= 0 AND progress <= 100)
);

-- Historique : plusieurs mises à jour par activité, triées par date de création.
CREATE INDEX idx_execution_work_item ON execution_update (work_item_id);
CREATE INDEX idx_execution_created ON execution_update (created_at);
