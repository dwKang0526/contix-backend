package com.contixlab.contix.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * WorkItem — Aggregate Root.
 * 업무 단위를 나타내며, 여러 TimelineEvent를 가진다.
 *
 * 상태 변경은 반드시 WorkItemStatusMachine.transition()을 통해 수행.
 * 직접 setStatus() 금지 (도메인 불변식 보호).
 */
@Entity
@Table(name = "work_items")
public class WorkItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WorkItemStatus status = WorkItemStatus.INITIATED;

    @Column(columnDefinition = "TEXT[]")
    private List<String> tags = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB")
    private Map<String, Object> metadata = Map.of();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    // ------------------------------------------------------------------
    // 상태 전이 (도메인 메서드)
    // 직접 setStatus() 대신 이 메서드 사용
    // ------------------------------------------------------------------

    /**
     * 상태를 전이한다.
     * 허용되지 않는 전이 시 IllegalStateException 발생.
     *
     * @param next 전이하려는 상태
     */
    public void transitionTo(WorkItemStatus next) {
        this.status = WorkItemStatusMachine.transition(this.status, next);
        this.updatedAt = Instant.now();

        if (next == WorkItemStatus.COMPLETED) {
            this.completedAt = Instant.now();
        }
    }

    // ------------------------------------------------------------------
    // 생성자
    // ------------------------------------------------------------------

    protected WorkItem() {} // JPA 기본 생성자

    public WorkItem(UUID organizationId, UUID ownerId, String title) {
        this.organizationId = organizationId;
        this.ownerId = ownerId;
        this.title = title;
    }

    // ------------------------------------------------------------------
    // Getters (setter는 status 제외하고만 허용)
    // ------------------------------------------------------------------

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getOwnerId() { return ownerId; }
    public UUID getParentId() { return parentId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public WorkItemStatus getStatus() { return status; }
    public List<String> getTags() { return tags; }
    public Map<String, Object> getMetadata() { return metadata; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getCompletedAt() { return completedAt; }

    public void setTitle(String title) { this.title = title; this.updatedAt = Instant.now(); }
    public void setDescription(String description) { this.description = description; this.updatedAt = Instant.now(); }
    public void setOwnerId(UUID ownerId) { this.ownerId = ownerId; this.updatedAt = Instant.now(); }
    public void setTags(List<String> tags) { this.tags = tags; this.updatedAt = Instant.now(); }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; this.updatedAt = Instant.now(); }
}
