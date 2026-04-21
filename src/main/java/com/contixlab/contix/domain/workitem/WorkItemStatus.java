package com.contixlab.contix.domain;

import java.util.Set;

/**
 * WorkItem 상태 enum.
 *
 * 상태 전이도:
 *
 *   INITIATED ──────────────────────→ IN_PROGRESS
 *                                          │
 *                          ┌──────────────┤
 *                          ↓              ↓
 *                   PENDING_DECISION   COMPLETED
 *                          │              │
 *                          └──────────────┴──→ ARCHIVED
 *                          │
 *                          ↓ (결정 완료)
 *                      IN_PROGRESS
 *
 * MVP 정책:
 *   - 모든 전이는 API 호출로 수동 처리
 *   - 자동 전이는 v2에서 추가 (아래 주석 참고)
 */
public enum WorkItemStatus {

    /**
     * GroupingEngine이 새 WorkItem을 생성했을 때의 초기 상태.
     * 아직 아무 TimelineEvent도 처리되지 않은 상태.
     *
     * → IN_PROGRESS: 첫 번째 TimelineEvent 도착 (v2: 자동) / 수동
     */
    INITIATED(Set.of("IN_PROGRESS")),

    /**
     * 업무가 활발히 진행 중인 상태.
     * 가장 오래 머무는 상태.
     *
     * → PENDING_DECISION: 결정이 필요한 이슈 발생 (v2: DECISION/ISSUE 이벤트 수신 시 자동) / 수동
     * → COMPLETED:        업무 완료 (수동)
     */
    IN_PROGRESS(Set.of("PENDING_DECISION", "COMPLETED")),

    /**
     * 의사결정 대기 중인 상태.
     * DECISION 또는 ISSUE 타입 이벤트가 수신됐지만 아직 해결되지 않은 상태.
     *
     * → IN_PROGRESS:  결정 완료 (v2: APPROVAL 이벤트 수신 시 자동) / 수동
     * → COMPLETED:    결정 없이 종료 (수동)
     */
    PENDING_DECISION(Set.of("IN_PROGRESS", "COMPLETED")),

    /**
     * 업무 완료 상태.
     * 인수인계 리포트 생성 가능한 상태.
     *
     * → IN_PROGRESS: 재개 필요 시 (수동)
     * → ARCHIVED:    완전 종료 (수동)
     */
    COMPLETED(Set.of("IN_PROGRESS", "ARCHIVED")),

    /**
     * 완전히 종료된 상태. 조회만 가능, 수정 불가.
     * 전이 없음 (terminal state).
     */
    ARCHIVED(Set.of());

    private final Set<String> allowedNextStatuses;

    WorkItemStatus(Set<String> allowedNextStatuses) {
        this.allowedNextStatuses = allowedNextStatuses;
    }

    /**
     * 해당 전이가 허용되는지 검증.
     *
     * @param next 전이하려는 상태
     * @return 허용 여부
     */
    public boolean canTransitionTo(WorkItemStatus next) {
        return allowedNextStatuses.contains(next.name());
    }
}
