package com.contixlab.contix.api;

import com.contixlab.contix.adapter.slack.SlackAdapter;
import com.contixlab.contix.domain.timeline.RawWebhookPayload;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Slack Event API webhook 수신 엔드포인트.
 *
 * Slack 앱 설정에서 Request URL로 등록:
 *   https://api.contixlab.com/webhook/slack
 */
@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final SlackAdapter slackAdapter;

    public WebhookController(SlackAdapter slackAdapter) {
        this.slackAdapter = slackAdapter;
    }

    /**
     * Slack Event API 수신.
     *
     * @param rawBody     Slack이 보낸 JSON 원문 (서명 검증에 원문 필요)
     * @param signature   X-Slack-Signature 헤더 (v0=... 형식)
     * @param timestamp   X-Slack-Request-Timestamp 헤더
     */
    @PostMapping("/slack")
    public ResponseEntity<?> receiveSlackEvent(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Slack-Signature",          required = false, defaultValue = "") String signature,
            @RequestHeader(value = "X-Slack-Request-Timestamp",  required = false, defaultValue = "") String timestamp
    ) {
        // url_verification — 웹훅 최초 등록 시 Slack이 challenge 검증
        if (rawBody.contains("\"type\":\"url_verification\"")) {
            String challenge = extractChallenge(rawBody);
            return ResponseEntity.ok(Map.of("challenge", challenge));
        }

        // HMAC 서명 헤더를 포함한 payload 생성 후 어댑터로 전달
        RawWebhookPayload payload = new RawWebhookPayload(rawBody, signature, timestamp);
        slackAdapter.handleWebhookEvent(payload);

        return ResponseEntity.ok().build();
    }

    private String extractChallenge(String rawBody) {
        // TODO: Jackson ObjectMapper로 파싱
        throw new UnsupportedOperationException("TODO: implement");
    }
}
