package com.contixlab.contix.adapter.slack;

import com.contixlab.contix.domain.timeline.EventType;
import com.contixlab.contix.domain.timeline.GroupingHint;
import com.contixlab.contix.domain.timeline.NormalizedEvent;
import com.contixlab.contix.domain.timeline.RawAdapterEvent;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Slack RawAdapterEvent → NormalizedEvent 변환.
 *
 * 주요 책임:
 *   1. EventType 분류 (룰 기반 키워드 매칭)
 *   2. payload 구성 (excerpt 추출, 전문 저장 X)
 *   3. GroupingHint 생성
 */
@Component
public class SlackNormalizer {

    // 의사결정 감지 키워드 (6종)
    private static final List<String> DECISION_KEYWORDS =
            List.of("확정", "결정", "승인", "채택", "최종", "확인됐", "결정됐");
    private static final List<String> ISSUE_KEYWORDS =
            List.of("이슈", "장애", "오류", "에러", "버그", "타임아웃", "실패");
    private static final List<String> APPROVAL_KEYWORDS =
            List.of("승인합니다", "approve", "lgtm", "OK입니다");

    public NormalizedEvent normalize(RawAdapterEvent raw) {
        // TODO: raw.rawPayload() JSON 파싱

        String text = extractText(raw.rawPayload());
        String channelId = extractChannelId(raw.rawPayload());
        String threadTs = extractThreadTs(raw.rawPayload());
        List<String> mentionedUserIds = extractMentions(raw.rawPayload());
        List<String> fileNames = extractFileNames(raw.rawPayload());

        EventType eventType = classifyEventType(text, fileNames);

        // excerpt: 최대 200자만 저장 (전문 X)
        String excerpt = text.length() > 200 ? text.substring(0, 200) + "..." : text;

        Map<String, Object> payload = buildPayload(eventType, excerpt, channelId, raw.actorExternalRef(), mentionedUserIds);

        GroupingHint hint = new GroupingHint(
                channelId,
                threadTs,
                extractKeywords(text),
                mentionedUserIds,
                fileNames
        );

        return new NormalizedEvent(
                raw.adapterKey(),
                raw.externalId(),
                eventType,
                raw.actorExternalRef(),
                raw.occurredAt(),
                payload,
                hint
        );
    }

    private EventType classifyEventType(String text, List<String> fileNames) {
        if (!fileNames.isEmpty()) return EventType.FILE;
        if (containsAny(text, APPROVAL_KEYWORDS)) return EventType.APPROVAL;
        if (containsAny(text, DECISION_KEYWORDS)) return EventType.DECISION;
        if (containsAny(text, ISSUE_KEYWORDS)) return EventType.ISSUE;
        return EventType.COMMUNICATION;
    }

    private Map<String, Object> buildPayload(EventType eventType, String excerpt,
                                              String channelId, String actorRef,
                                              List<String> mentions) {
        return switch (eventType) {
            case DECISION -> Map.of(
                    "excerpt", excerpt,
                    "channelId", channelId,
                    "decidedBy", actorRef != null ? actorRef : ""
            );
            case ISSUE -> Map.of(
                    "excerpt", excerpt,
                    "channelId", channelId,
                    "severity", "MEDIUM"  // TODO: 키워드로 severity 판별
            );
            default -> Map.of(
                    "excerpt", excerpt,
                    "channelId", channelId,
                    "mentionedUserIds", mentions
            );
        };
    }

    // ------------------------------------------------------------------
    // private helpers (stub — JSON 파싱 구현 필요)
    // ------------------------------------------------------------------

    private String extractText(String rawPayload) { return ""; }
    private String extractChannelId(String rawPayload) { return ""; }
    private String extractThreadTs(String rawPayload) { return null; }
    private String extractActorRef(String rawPayload) { return ""; }
    private List<String> extractMentions(String rawPayload) { return List.of(); }
    private List<String> extractFileNames(String rawPayload) { return List.of(); }
    private List<String> extractKeywords(String text) { return List.of(); }

    private boolean containsAny(String text, List<String> keywords) {
        return keywords.stream().anyMatch(text::contains);
    }
}
