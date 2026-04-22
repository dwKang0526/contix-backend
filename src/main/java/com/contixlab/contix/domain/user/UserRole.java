package com.contixlab.contix.domain.user;

/**
 * 사용자 역할.
 * DB user_role ENUM과 동일한 값을 유지해야 합니다.
 *
 * OWNER   : 조직 최초 생성자 (대표) — MANAGER 권한 포함
 * ADMIN   : 조직 관리자 — MANAGER 권한 포함
 * MANAGER : 팀장 — 팀 전체 업무 조회, 리스크 알림, 인수인계 승인
 * MEMBER  : 일반 팀원 — 본인 업무만 조회
 */
public enum UserRole {
    OWNER,
    ADMIN,
    MANAGER,
    MEMBER;

    /** MANAGER급 이상 여부 (팀장 뷰 접근 가능) */
    public boolean isManagerOrAbove() {
        return this == OWNER || this == ADMIN || this == MANAGER;
    }
}
