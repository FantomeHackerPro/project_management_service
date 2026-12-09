-- V2 — Module organisation : organisations, invitations, adhésions, permissions Admin.
-- Voir DB_MODEL.md §3.1..3.4. Colonnes techniques communes : created_at/updated_at/
-- created_by/updated_by/version/deleted_at.

CREATE TABLE organization (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    name          varchar(200) NOT NULL,
    description   text,
    status        varchar(32)  NOT NULL,
    owner_user_id varchar(255) NOT NULL,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    created_by    varchar(255),
    updated_by    varchar(255),
    version       bigint       NOT NULL DEFAULT 0,
    deleted_at    timestamptz
);

CREATE INDEX idx_organization_owner ON organization (owner_user_id);
CREATE INDEX idx_organization_status ON organization (status);

CREATE TABLE organization_invitation (
    id                 uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id    uuid         NOT NULL REFERENCES organization (id),
    invitee_user_id    varchar(255) NOT NULL,
    invitee_email      varchar(320),
    invited_by_user_id varchar(255) NOT NULL,
    status             varchar(32)  NOT NULL,
    token_reference    varchar(255) NOT NULL,
    expires_at         timestamptz  NOT NULL,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    created_by         varchar(255),
    updated_by         varchar(255),
    version            bigint       NOT NULL DEFAULT 0,
    deleted_at         timestamptz
);

CREATE INDEX idx_invitation_org ON organization_invitation (organization_id);
CREATE INDEX idx_invitation_invitee ON organization_invitation (invitee_user_id);
CREATE INDEX idx_invitation_status ON organization_invitation (status);

-- Une seule invitation en attente par (organisation, invité) à la fois (à valider — OQ-003).
CREATE UNIQUE INDEX uq_invitation_pending
    ON organization_invitation (organization_id, invitee_user_id)
    WHERE status = 'PENDING';

CREATE TABLE organization_membership (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id uuid         NOT NULL REFERENCES organization (id),
    user_id         varchar(255) NOT NULL,
    status          varchar(32)  NOT NULL,
    joined_at       timestamptz,
    created_at      timestamptz  NOT NULL,
    updated_at      timestamptz  NOT NULL,
    created_by      varchar(255),
    updated_by      varchar(255),
    version         bigint       NOT NULL DEFAULT 0,
    deleted_at      timestamptz
);

CREATE INDEX idx_org_membership_org ON organization_membership (organization_id);
CREATE INDEX idx_org_membership_user ON organization_membership (user_id);
CREATE UNIQUE INDEX uq_org_membership ON organization_membership (organization_id, user_id);

CREATE TABLE organization_permission_grant (
    id                 uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id    uuid         NOT NULL REFERENCES organization (id),
    admin_user_id      varchar(255) NOT NULL,
    permission_code    varchar(100) NOT NULL,
    granted_by_user_id varchar(255) NOT NULL,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    created_by         varchar(255),
    updated_by         varchar(255),
    version            bigint       NOT NULL DEFAULT 0,
    deleted_at         timestamptz
);

CREATE INDEX idx_perm_grant_org_admin ON organization_permission_grant (organization_id, admin_user_id);
CREATE UNIQUE INDEX uq_perm_grant
    ON organization_permission_grant (organization_id, admin_user_id, permission_code);
