-- =============================================================
-- V2: 백필 잡 테이블 추가
-- =============================================================

-- ENUM: 백필 잡 상태
CREATE TYPE backfill_status AS ENUM (
    'PENDING',      -- 잡 생성됨, 아직 시작 안 함
    'IN_PROGRESS',  -- 수집 진행 중
    'COMPLETED',    -- 완료
    'FAILED',       -- 실패 (error_message 참고)
    'CANCELLED'     -- 사용자 취소
);

-- -------------------------------------------------------
-- backfill_jobs
-- -------------------------------------------------------
-- 비동기 백그라운드 수집 작업의 상태·진행률 추적.
-- 프론트 온보딩 Step 3에서 GET /backfill-jobs/{id} 폴링으로 진행률 표시.
-- 실패 시 재시작 가능 (from_date ~ to_date 범위 재사용).

CREATE TABLE backfill_jobs (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID            NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    source_adapter_id   UUID            NOT NULL REFERENCES source_adapters(id) ON DELETE CASCADE,

    -- 수집 대상 기간
    from_date           TIMESTAMPTZ     NOT NULL,
    to_date             TIMESTAMPTZ     NOT NULL,

    -- 상태 및 진행률
    status              backfill_status NOT NULL DEFAULT 'PENDING',
    total_channels      INT             NOT NULL DEFAULT 0,   -- 수집 대상 채널 수 (잡 시작 시 설정)
    processed_channels  INT             NOT NULL DEFAULT 0,   -- 처리 완료된 채널 수
    total_events        INT             NOT NULL DEFAULT 0,   -- 수집된 총 이벤트 수

    -- 오류 정보
    error_message       TEXT,

    -- 타임스탬프
    started_at          TIMESTAMPTZ,
    completed_at        TIMESTAMPTZ,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT now(),

    -- 유효성 검증
    CONSTRAINT chk_date_range CHECK (from_date < to_date),
    CONSTRAINT chk_processed_lte_total CHECK (processed_channels <= total_channels)
);

-- 조회 인덱스
CREATE INDEX idx_backfill_jobs_org       ON backfill_jobs (organization_id);
CREATE INDEX idx_backfill_jobs_adapter   ON backfill_jobs (source_adapter_id);
CREATE INDEX idx_backfill_jobs_status    ON backfill_jobs (status) WHERE status IN ('PENDING', 'IN_PROGRESS');

-- -------------------------------------------------------
-- RLS (Row Level Security)
-- -------------------------------------------------------
ALTER TABLE backfill_jobs ENABLE ROW LEVEL SECURITY;

-- 조직 멤버만 자신의 조직 잡 접근 가능
CREATE POLICY backfill_jobs_org_isolation ON backfill_jobs
    USING (organization_id = current_setting('app.current_organization_id', true)::UUID);
