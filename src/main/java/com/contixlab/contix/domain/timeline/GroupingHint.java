package com.contixlab.contix.domain.timeline;

import java.util.List;

/**
 * GroupingEngine이 WorkItem 매칭에 사용하는 힌트 정보.
 * NormalizedEvent에 포함되어 전달된다.
 *
 * 각 룰이 사용하는 필드:
 *   EmailThreadRule      → threadTs
 *   KeywordSignatureRule → keywords
 *   ParticipantCluster   → participantIds
 *   FileNameMatchRule    → fileNames
 *   TimeProximityRule    → channelId + NormalizedEvent.occurredAt
 */
public record GroupingHint(

        /** Slack 채널 ID. ex) "C04XXXXX" */
        String channelId,

        /**
         * Slack 스레드 루트 메시지의 ts.
         * 스레드 답글이면 parent_ts, 일반 메시지면 null.
         * EmailThreadRule에서 사용.
         */
        String threadTs,

        /**
         * 이벤트 내용에서 추출한 핵심 키워드.
         * ex) ["API 스키마", "PostgreSQL", "인증 모듈"]
         * KeywordSignatureRule에서 사용.
         */
        List<String> keywords,

        /**
         * 이벤트에 참여한 사용자 외부 ID 목록.
         * Slack: mention된 user_id (ex: ["U01XXXXX", "U02XXXXX"])
         * ParticipantClusterRule에서 사용.
         */
        List<String> participantIds,

        /**
         * 첨부 파일명 목록.
         * ex) ["API_schema_v2.yaml", "spec.pdf"]
         * FileNameMatchRule에서 사용.
         */
        List<String> fileNames

) {}
