package com.contixlab.contix.adapter.slack;

import com.contixlab.contix.domain.timeline.NormalizedEvent;
import com.contixlab.contix.domain.timeline.RawAdapterEvent;
import com.contixlab.contix.domain.timeline.RawWebhookPayload;
import com.contixlab.contix.engine.GroupingEngine;
import com.contixlab.contix.port.ISourceAdapter;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Slack 어댑터.
 *
 * 수집 방식 두 가지:
 *   1. backfill()           — BackfillJobService에서 호출. Web API 일괄 수집.
 *   2. handleWebhookEvent() — WebhookController에서 호출. Event API 실시간 수신.
 *
 * 두 방식 모두 최종적으로 SlackNormalizer → GroupingEngine 으로 이어짐.
 */
@Component
public class SlackAdapter implements ISourceAdapter {

    private final SlackClient slackClient;
    private final SlackNormalizer normalizer;
    private final GroupingEngine groupingEngine;

    // TODO: sourceAdapterId를 주입받아 DB에서 checkpoint 읽기/쓰기 구현
    // private final SourceAdapterRepository sourceAdapterRepository;

    public SlackAdapter(SlackClient slackClient,
                        SlackNormalizer normalizer,
                        GroupingEngine groupingEngine) {
        this.slackClient = slackClient;
        this.normalizer = normalizer;
        this.groupingEngine = groupingEngine;
    }

    @Override
    public String getAdapterKey() {
        return "slack";
    }

    // ------------------------------------------------------------------
    // 웹훅 방식 (실시간)
    // ------------------------------------------------------------------

    /**
     * Slack Event API가 POST /webhook/slack 으로 밀어준 이벤트 처리.
     * RawWebhookPayload에 담긴 rawJson + 서명 헤더로 HMAC 검증 후 처리.
     */
    @Override
    public void handleWebhookEvent(RawWebhookPayload payload) {
        // TODO: Slack Signing Secret으로 서명 검증 (반드시 필요)
        // verifySlackSignature(payload.slackSignature(), payload.timestamp(), payload.rawJson());

        // TODO: rawJson 파싱 → type 필드 확인
        // "url_verification" 타입이면 challenge 값만 반환 (최초 웹훅 등록 시)
        // "event_callback" 타입이면 아래 처리

        RawAdapterEvent raw = parseWebhookPayload(payload.rawJson());
        processRawEvent(raw);
    }

    // ------------------------------------------------------------------
    // 배치 백필
    // ------------------------------------------------------------------

    /**
     * from ~ to 구간의 메시지를 Slack Web API로 일괄 수집.
     * 구독 중인 모든 채널을 순회하며 conversations.history 호출.
     *
     * Rate limit: Tier 3 = 50 req/min → 채널당 1.2초 간격 권장.
     * 중복 방지: external_id UNIQUE constraint (idempotent).
     *
     * @param from 수집 시작 시점 (inclusive)
     * @param to   수집 종료 시점 (inclusive)
     * @return 수집된 raw 이벤트 목록
     */
    @Override
    public List<RawAdapterEvent> backfill(Instant from, Instant to) {
        // TODO: DB(slack_channel_subscriptions)에서 구독 채널 목록 조회
        // TODO: 각 채널에 대해 slackClient.getChannelHistory(channelId, from, to) 호출
        //       cursor 기반 페이지네이션 처리 (has_more = true 이면 반복)
        // TODO: Slack API rate limit 처리 (Tier 3 = 50 req/min)
        //       Thread.sleep(1_200) 또는 RateLimiter 사용
        return List.of(); // stub
    }

    // ------------------------------------------------------------------
    // 체크포인트
    // ------------------------------------------------------------------

    @Override
    public Instant getCheckpoint() {
        // TODO: DB에서 source_adapters.checkpoint 조회
        // checkpoint가 null이면 호출부(BackfillJobService)에서 플랜 허용 최대 범위로 처리
        return null;
    }

    @Override
    public void saveCheckpoint(Instant timestamp) {
        // TODO: DB source_adapters.checkpoint 업데이트
    }

    // ------------------------------------------------------------------
    // 공통 처리 (웹훅/백필 모두 여기서 합류)
    // ------------------------------------------------------------------

    /**
     * RawAdapterEvent → NormalizedEvent → GroupingEngine.
     * handleWebhookEvent()와 backfill() 결과 모두 이 메서드로 합류.
     */
    public void processRawEvent(RawAdapterEvent raw) {
        NormalizedEvent normalized = normalizer.normalize(raw);
        groupingEngine.process(normalized);
    }

    // ------------------------------------------------------------------
    // private helpers (stub)
    // ------------------------------------------------------------------

    private RawAdapterEvent parseWebhookPayload(String rawJson) {
        // TODO: Jackson ObjectMapper로 JSON 파싱
        // Slack event_callback 구조:
        // {
        //   "type": "event_callback",
        //   "event": {
        //     "type": "message",
        //     "ts": "1234567890.123456",
        //     "user": "U01XXXXX",
        //     "text": "...",
        //     "channel": "C04XXXXX"
        //   }
        // }
        throw new UnsupportedOperationException("TODO: implement");
    }
}
