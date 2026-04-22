package com.contixlab.contix.domain.timeline;

import java.time.Instant;

/**
 * 어댑터가 외부 소스에서 수집한 원시 이벤트.
 * 정규화(Normalization) 전 상태 — 소스별 포맷 그대로 보존.
 *
 * backfill()과 handleWebhookEvent() 모두 이 객체를 생성해
 * GroupingEngine으로 넘긴다.
 */
public record RawAdapterEvent(

        /** 어댑터 식별자. ex) "slack" */
        String adapterKey,

        /**
         * 외부 시스템의 고유 ID.
         * Slack: message ts (ex: "1234567890.123456")
         * → timeline_events.external_id와 매핑됨
         * → UNIQUE(source_adapter, external_id)로 중복 방지
         */
        String externalId,

        /** 외부 소스가 보낸 JSON 원문 (파싱 전) */
        String rawPayload,

        /** 이벤트 발생 시각 (Slack: ts 필드를 Instant로 변환) */
        Instant occurredAt,

        /** Slack 워크스페이스 ID / Gmail 계정 등 소스 식별자 */
        String workspaceId,

        /**
         * 이벤트를 발생시킨 외부 사용자 ID.
         * Slack: user_id (ex: "U01XXXXX")
         */
        String actorExternalRef

) {}
