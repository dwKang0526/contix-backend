package com.contixlab.contix.domain;

/**
 * WorkItem 상태 전이 검증기.
 *
 * MVP 정책: 모든 전이는 수동 (API 호출)
 * v2 자동 전이 계획은 하단 주석 참고.
 */
public class WorkItemStatusMachine {

    /**
     * 상태 전이를 검증하고 수행.
     * 허용되지 않는 전이 시 예외 발생.
     *
     * 사용 예:
     *   workItem.setStatus(
     *       WorkItemStatusMachine.transition(workItem.getStatus(), WorkItemStatus.COMPLETED)
     *   );
     *
     * @param current 현재 상태
     * @param next    전이하려는 상태
     * @return next (검증 통과 시)
     * @throws IllegalStateException 허용되지 않는 전이
     */
    public static WorkItemStatus transition(WorkItemStatus current, WorkItemStatus next) {
        if (!current.canTransitionTo(next)) {
            throw new IllegalStateException(
                    "허용되지 않는 상태 전이: %s → %s".formatted(current, next)
            );
        }
        return next;
    }

    // ------------------------------------------------------------------
    // v2 자동 전이 계획 (GroupingEngine에서 이벤트 처리 후 호출 예정)
    // ------------------------------------------------------------------

    /**
     * [v2] TimelineEvent 수신 시 자동 전이 검토.
     *
     * INITIATED → IN_PROGRESS:
     *   트리거: WorkItem에 첫 번째 TimelineEvent가 저장될 때
     *
     * IN_PROGRESS → PENDING_DECISION:
     *   트리거: DECISION 또는 ISSUE 타입 이벤트 수신
     *   조건:   payload.excerpt에 의문형 키워드 포함
     *           ("어떻게 할까요?", "검토 필요", "결정이 필요" 등)
     *
     * PENDING_DECISION → IN_PROGRESS:
     *   트리거: APPROVAL 타입 이벤트 수신
     *   조건:   동일 WorkItem 내에서 APPROVAL 이벤트가 감지될 때
     *
     * 구현 위치: GroupingEngine.process() 마지막 단계에서 호출
     *
     * public static Optional<WorkItemStatus> suggestAutoTransition(
     *         WorkItemStatus current, EventType incomingEventType, String excerpt) {
     *     return switch (current) {
     *         case INITIATED -> Optional.of(WorkItemStatus.IN_PROGRESS);
     *         case IN_PROGRESS -> (incomingEventType == EventType.DECISION
     *                              || incomingEventType == EventType.ISSUE)
     *                 ? Optional.of(WorkItemStatus.PENDING_DECISION)
     *                 : Optional.empty();
     *         case PENDING_DECISION -> incomingEventType == EventType.APPROVAL
     *                 ? Optional.of(WorkItemStatus.IN_PROGRESS)
     *                 : Optional.empty();
     *         default -> Optional.empty();
     *     };
     * }
     */
}
