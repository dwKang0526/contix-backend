package com.contixlab.contix.adapter.slack;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Slack Web API 클라이언트 stub.
 * backfill() 구현 시 conversations.history API 호출에 사용.
 *
 * Rate limit: Tier 3 = 50 req/min
 */
@Component
public class SlackClient {

    @Value("${slack.bot-token}")
    private String botToken;

    /**
     * conversations.history API로 채널 메시지 조회.
     * TODO: WebClient 또는 RestClient로 구현
     *
     * @param channelId Slack 채널 ID
     * @param oldest    조회 시작 ts (Unix timestamp)
     * @param latest    조회 종료 ts (Unix timestamp)
     * @param cursor    페이지네이션 커서 (null이면 첫 페이지)
     * @return Slack API 응답 JSON 문자열
     */
    public String getChannelHistory(String channelId, String oldest, String latest, String cursor) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement Slack Web API call");
    }
}
