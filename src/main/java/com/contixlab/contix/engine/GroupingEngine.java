package com.contixlab.contix.engine;

import com.contixlab.contix.domain.timeline.NormalizedEvent;
import org.springframework.stereotype.Component;

/**
 * 룰 기반 그루핑 엔진 stub.
 *
 * NormalizedEvent를 받아 기존 WorkItem에 매핑하거나 새 WorkItem을 생성.
 *
 * 구현 예정 룰 (7가지):
 *   1. ExactExternalIdRule    — external_id가 이미 존재하면 중복 skip
 *   2. EmailThreadRule        — 같은 threadTs면 동일 WorkItem
 *   3. KeywordSignatureRule   — 키워드 유사도 기반 매칭
 *   4. ParticipantClusterRule — 참여자 집합이 동일하면 같은 WorkItem
 *   5. FileNameMatchRule      — 동일 파일명이면 같은 WorkItem
 *   6. TimeProximityRule      — 같은 채널, 15분 이내면 같은 WorkItem
 *   7. ManualOverrideRule     — 사용자가 수동으로 지정한 매핑 우선 적용
 */
@Component
public class GroupingEngine {

    /**
     * 이벤트를 처리하여 WorkItem에 할당.
     * TODO: 룰 체인 구현
     */
    public void process(NormalizedEvent event) {
        // TODO: implement rule chain
    }
}
