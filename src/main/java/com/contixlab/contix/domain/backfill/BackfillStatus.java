package com.contixlab.contix.domain.backfill;

public enum BackfillStatus {
    PENDING,      // 잡 생성됨, 아직 시작 안 함
    IN_PROGRESS,  // 수집 진행 중
    COMPLETED,    // 완료
    FAILED,       // 실패 (error_message 참고)
    CANCELLED     // 사용자 취소
}
