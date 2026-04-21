package com.contixlab.contix.api;

import com.contixlab.contix.adapter.slack.SlackAdapter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Slack Event API webhook 수신 엔드포인트.
 *
 * Slack 앱 설정에서 Request URL로 등록:
 *   https://api.contixlab.com/webhook/slack
 *
 * Slack이 이벤트 발생 시 POST로 밀어줌 (push 방식).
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
     * 두 가지 케이스 처리:
     *   1. url_verification — 웹훅 등록 시 Slack이 challenge 값 검증
     *   2. event_callback   — 실제 이벤트 (메시지, 파일 공유 등)
     *
     * @param rawPayload Slack이 보낸 JSON 원문 (@RequestBody String으로 받아야
     *                   Slack Signing Secret 서명 검증 시 원문 사용 가능)
     */
    @PostMapping("/slack")
    public ResponseEntity<?> receiveSlackEvent(@RequestBody String rawPayload) {

        // TODO: Slack Signing Secret 서명 검증
        // X-Slack-Signature, X-Slack-Request-Timestamp 헤더 사용
        // 검증 실패 시 403 반환

        // url_verification 처리 (웹훅 최초 등록 시 1회 발생)
        if (rawPayload.contains("\"type\":\"url_verification\"")) {
            String challenge = extractChallenge(rawPayload);
            return ResponseEntity.ok(Map.of("challenge", challenge));
        }

        // 실제 이벤트 처리 (비동기 권장 — 3초 안에 200 응답 필요)
        slackAdapter.handleWebhookEvent(rawPayload);

        return ResponseEntity.ok().build();
    }

    private String extractChallenge(String rawPayload) {
        // TODO: Jackson으로 파싱
        // {"type":"url_verification","challenge":"..."}
        throw new UnsupportedOperationException("TODO: implement");
    }
}
