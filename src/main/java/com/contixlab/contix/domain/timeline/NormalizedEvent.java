package com.contixlab.contix.domain.timeline;

import java.time.Instant;
import java.util.Map;

/**
 * 어댑터가 수집한 RawAdapterEvent를 정규화한 결과.
 * 소스(Slack/Gmail 등)에 관계없이 동일한 구조를 가진다.
 *
 * 흐름: RawAdapterEvent → (SlackNormalizer) → NormalizedEvent → GroupingEngine
 */
public record NormalizedEvent(

        /** 어댑터 식별자. ex) "slack" */
        String adapterKey,

        /**
         * 외부 고유 ID.
         * timeline_events.external_id와 매핑됨.
         * UNIQUE(source_adapter, external_id)로 중복 방지.
         */
        String externalId,

        /**
         * AI/룰이 분류한 이벤트 타입.
         * COMMUNICATION, FILE, DECISION, STATUS, MEETING, APPROVAL, EXTERNAL, ISSUE
         */
        EventType eventType,

        /**
         * 이벤트를 발생시킨 외부 사용자 ID.
         * Slack: user_id (ex: "U01XXXXX")
         */
        String actorExternalRef,

        /** 이벤트 발생 시각 */
        Instant occurredAt,

        /**
         * DB timeline_events.payload에 저장될 구조화 데이터.
         * 이벤트 타입별 스키마는 docs/schema.sql 참고.
         * 핵심 원칙: 전문(全文) 아닌 excerpt(발췌)만 포함.
         */
        Map<String, Object> payload,

        /** GroupingEngine이 WorkItem 매칭에 사용하는 힌트 */
        GroupingHint groupingHint

) {}
