package com.contixlab.contix.domain.timeline;

/**
 * 타임라인 이벤트 타입.
 * 프론트엔드 lib/types.ts의 EventType과 동기화 필수.
 */
public enum EventType {
    COMMUNICATION,  // 일반 대화, 미팅 노트
    FILE,           // 파일 업로드/공유
    DECISION,       // 의사결정 확정
    STATUS,         // WorkItem 상태 변경
    MEETING,        // 미팅/회의
    APPROVAL,       // 승인
    EXTERNAL,       // 외부(고객사, 파트너) 관련
    ISSUE           // 이슈/장애
}
