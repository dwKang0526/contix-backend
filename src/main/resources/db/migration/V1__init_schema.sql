-- =============================================================
-- V1: Contix 초기 스키마
-- =============================================================

-- -------------------------------------------------------
-- ENUM types
-- -------------------------------------------------------

CREATE TYPE work_item_status AS ENUM (
    'INITIATED',
    'IN_PROGRESS',
    'PENDING_DECISION',
    'COMPLETED',
    'ARCHIVED'
);

CREATE TYPE event_type AS ENUM (
    'COMMUNICATION',
    'FILE',
    'DECISION',
    'STATUS',
    'MEETING',
    'APPROVAL',
    'EXTERNAL',
    'ISSUE'
);

CREATE TYPE adapter_type AS ENUM (
    'slack',
    'gmail',
    'gdrive'
);

CREATE TYPE user_role AS ENUM (
    'OWNER',
    'ADMIN',
    'MEMBER'
);

CREATE TYPE org_plan AS ENUM (
    'FREE',
    'TEAM',
    'BUSINESS',
    'ENTERPRISE'
);

-- -------------------------------------------------------
-- organizations (고객사)
-- -------------------------------------------------------

CREATE TABLE organizations (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255)  NOT NULL,
    slug            VARCHAR(100)  NOT NULL UNIQUE,
    plan            org_plan      NOT NULL DEFAULT 'FREE',
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- -------------------------------------------------------
-- users
-- -------------------------------------------------------

CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID          NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email           VARCHAR(255)  NOT NULL UNIQUE,
    name            VARCHAR(255)  NOT NULL,
    role            user_role     NOT NULL DEFAULT 'MEMBER',
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_users_organization_id ON users(organization_id);

-- -------------------------------------------------------
-- source_adapters
-- -------------------------------------------------------

CREATE TABLE source_adapters (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID          NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    adapter_type        adapter_type  NOT NULL,
    workspace_id        VARCHAR(255)  NOT NULL,
    workspace_name      VARCHAR(255),
    bot_token_encrypted TEXT,
    bot_user_id         VARCHAR(255),
    authed_user_id      VARCHAR(255),
    scopes              TEXT[],
    checkpoint          TIMESTAMPTZ,
    status              VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (organization_id, adapter_type, workspace_id)
);

CREATE INDEX idx_source_adapters_organization_id ON source_adapters(organization_id);

-- -------------------------------------------------------
-- slack_channel_subscriptions
-- -------------------------------------------------------

CREATE TABLE slack_channel_subscriptions (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    source_adapter_id   UUID          NOT NULL REFERENCES source_adapters(id) ON DELETE CASCADE,
    channel_id          VARCHAR(255)  NOT NULL,
    channel_name        VARCHAR(255),
    is_active           BOOLEAN       NOT NULL DEFAULT true,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (source_adapter_id, channel_id)
);

-- -------------------------------------------------------
-- work_items
-- -------------------------------------------------------

CREATE TABLE work_items (
    id              UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID             NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    owner_id        UUID             REFERENCES users(id) ON DELETE SET NULL,
    parent_id       UUID             REFERENCES work_items(id) ON DELETE SET NULL,
    title           VARCHAR(500)     NOT NULL,
    description     TEXT,
    status          work_item_status NOT NULL DEFAULT 'INITIATED',
    tags            TEXT[]           NOT NULL DEFAULT '{}',
    metadata        JSONB            NOT NULL DEFAULT '{}',
    created_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ
);

CREATE INDEX idx_work_items_organization_id  ON work_items(organization_id);
CREATE INDEX idx_work_items_owner_id         ON work_items(owner_id);
CREATE INDEX idx_work_items_status           ON work_items(status);
CREATE INDEX idx_work_items_tags             ON work_items USING GIN(tags);
CREATE INDEX idx_work_items_metadata         ON work_items USING GIN(metadata);

-- -------------------------------------------------------
-- timeline_events
-- -------------------------------------------------------

CREATE TABLE timeline_events (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    work_item_id        UUID         NOT NULL REFERENCES work_items(id) ON DELETE CASCADE,
    source_adapter_id   UUID         REFERENCES source_adapters(id) ON DELETE SET NULL,
    event_type          event_type   NOT NULL,
    source_adapter      VARCHAR(50)  NOT NULL,
    external_id         VARCHAR(500) NOT NULL,
    occurred_at         TIMESTAMPTZ  NOT NULL,
    payload             JSONB        NOT NULL DEFAULT '{}',
    actor_id            UUID         REFERENCES users(id) ON DELETE SET NULL,
    actor_external_ref  VARCHAR(255),
    is_key_event        BOOLEAN      NOT NULL DEFAULT false,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (source_adapter, external_id)
);

CREATE INDEX idx_timeline_events_work_item_id  ON timeline_events(work_item_id);
CREATE INDEX idx_timeline_events_occurred_at   ON timeline_events(occurred_at DESC);
CREATE INDEX idx_timeline_events_event_type    ON timeline_events(event_type);
CREATE INDEX idx_timeline_events_is_key_event  ON timeline_events(is_key_event) WHERE is_key_event = true;
CREATE INDEX idx_timeline_events_payload       ON timeline_events USING GIN(payload);

-- -------------------------------------------------------
-- grouping_decisions
-- -------------------------------------------------------

CREATE TABLE grouping_decisions (
    id                      UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    timeline_event_id       UUID         NOT NULL REFERENCES timeline_events(id) ON DELETE CASCADE,
    matched_work_item_id    UUID         REFERENCES work_items(id) ON DELETE SET NULL,
    rule_name               VARCHAR(100) NOT NULL,
    confidence              DECIMAL(3,2) NOT NULL CHECK (confidence BETWEEN 0 AND 1),
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_grouping_decisions_timeline_event_id    ON grouping_decisions(timeline_event_id);
CREATE INDEX idx_grouping_decisions_matched_work_item_id ON grouping_decisions(matched_work_item_id);

-- -------------------------------------------------------
-- prompt_templates
-- -------------------------------------------------------

CREATE TABLE prompt_templates (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL,
    version     INTEGER      NOT NULL DEFAULT 1,
    content     TEXT         NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT false,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (name, version)
);

-- -------------------------------------------------------
-- Row Level Security (RLS)
-- -------------------------------------------------------

ALTER TABLE work_items       ENABLE ROW LEVEL SECURITY;
ALTER TABLE timeline_events  ENABLE ROW LEVEL SECURITY;
ALTER TABLE source_adapters  ENABLE ROW LEVEL SECURITY;
ALTER TABLE users            ENABLE ROW LEVEL SECURITY;

CREATE POLICY org_isolation ON work_items
    USING (organization_id = current_setting('app.current_org_id')::UUID);

CREATE POLICY org_isolation ON timeline_events
    USING (work_item_id IN (
        SELECT id FROM work_items
        WHERE organization_id = current_setting('app.current_org_id')::UUID
    ));

CREATE POLICY org_isolation ON source_adapters
    USING (organization_id = current_setting('app.current_org_id')::UUID);

CREATE POLICY org_isolation ON users
    USING (organization_id = current_setting('app.current_org_id')::UUID);
