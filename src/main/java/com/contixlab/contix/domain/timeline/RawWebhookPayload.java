package com.contixlab.contix.domain.timeline;

/**
 * Slack Event API가 POST로 밀어준 웹훅 원본 데이터.
 * 서명 검증에 필요한 헤더값을 rawJson과 함께 묶어서 전달.
 *
 * WebhookController → SlackAdapter.handleWebhookEvent() 경로에서 사용.
 */
public record RawWebhookPayload(

        /** Slack이 보낸 JSON 원문. 서명 검증 시 이 원문 그대로 사용해야 함. */
        String rawJson,

        /** X-Slack-Signature 헤더 값. ex) "v0=abc123..." */
        String slackSignature,

        /** X-Slack-Request-Timestamp 헤더 값. 재전송 공격 방지용. */
        String timestamp

) {}
