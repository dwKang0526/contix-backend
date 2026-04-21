package com.contixlab.contix.port;

import com.contixlab.contix.domain.timeline.RawAdapterEvent;
import com.contixlab.contix.domain.timeline.RawWebhookPayload;

import java.time.Instant;
import java.util.List;

/**
 * 외부 소스(Slack, Gmail 등) 연동 어댑터 인터페이스.
 *
 * 두 가지 수집 경로:
 *   1. handleWebhookEvent() — 실시간 (Slack Event API push)
 *   2. backfill()           — 배치 (과거 데이터 소급 수집)
 *
 * 두 경로 모두 동일한 GroupingEngine을 통과함.
 */
public interface ISourceAdapter {

    /**
     * 어댑터 식별자.
     * DB source_adapters.adapter_type, timeline_events.source_adapter 값과 일치.
     * ex) "slack", "gmail", "gdrive"
     */
    String getAdapterKey();

    // ------------------------------------------------------------------
    // 실시간 수집 (Slack Event API webhook)
    // ------------------------------------------------------------------

    /**
     * Slack이 POST /webhook/slack 으로 밀어준 이벤트 처리.
     * WebhookController에서 호출.
     *
     * @param payload rawJson + 서명 헤더 묶음
     */
    void handleWebhookEvent(RawWebhookPayload payload);

    // ------------------------------------------------------------------
    // 배치 백필 (과거 데이터 소급 수집)
    // ------------------------------------------------------------------

    /**
     * from ~ to 구간의 이벤트를 외부 API에서 일괄 수집.
     * BackfillJobService에서 호출. 플랜별 허용 범위는 호출부에서 검증.
     *
     * Slack API rate limit 주의: 1 req/sec
     * 중복 방지: external_id UNIQUE constraint로 보장 (idempotent)
     *
     * @param from  수집 시작 시점 (inclusive)
     * @param to    수집 종료 시점 (inclusive)
     * @return 수집된 raw 이벤트 목록
     */
    List<RawAdapterEvent> backfill(Instant from, Instant to);

    // ------------------------------------------------------------------
    // 체크포인트 (증분 백필 중복 방지)
    // ------------------------------------------------------------------

    /**
     * DB source_adapters.checkpoint 조회.
     * null이면 플랜 허용 최대 범위를 반환 (호출부에서 처리).
     */
    Instant getCheckpoint();

    /**
     * 수집 완료 후 checkpoint 저장.
     * backfill() 성공 후 반드시 호출.
     */
    void saveCheckpoint(Instant timestamp);
}
