package com.contixlab.contix.domain.backfill;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * 백필 잡 엔티티.
 * 비동기 백그라운드 수집 작업의 상태와 진행률을 추적.
 *
 * 프론트 온보딩 Step 3에서 GET /backfill-jobs/{id} 폴링으로 진행률 표시.
 * 실패 시 재시작 가능 (from_date ~ to_date 범위 재사용).
 */
@Entity
@Table(name = "backfill_jobs")
public class BackfillJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "source_adapter_id", nullable = false)
    private UUID sourceAdapterId;

    @Column(name = "from_date", nullable = false)
    private Instant fromDate;

    @Column(name = "to_date", nullable = false)
    private Instant toDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackfillStatus status = BackfillStatus.PENDING;

    /** 수집 대상 채널 수 (잡 시작 시 설정) */
    @Column(name = "total_channels", nullable = false)
    private int totalChannels = 0;

    /** 처리 완료된 채널 수 */
    @Column(name = "processed_channels", nullable = false)
    private int processedChannels = 0;

    /** 수집된 총 이벤트 수 */
    @Column(name = "total_events", nullable = false)
    private int totalEvents = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected BackfillJob() {}

    public BackfillJob(UUID organizationId, UUID sourceAdapterId, Instant fromDate, Instant toDate) {
        this.organizationId = organizationId;
        this.sourceAdapterId = sourceAdapterId;
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    // ------------------------------------------------------------------
    // 상태 전이 메서드
    // ------------------------------------------------------------------

    public void start(int totalChannels) {
        this.status = BackfillStatus.IN_PROGRESS;
        this.totalChannels = totalChannels;
        this.startedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void completeChannel(int eventsCollected) {
        this.processedChannels++;
        this.totalEvents += eventsCollected;
        this.updatedAt = Instant.now();
    }

    public void complete() {
        this.status = BackfillStatus.COMPLETED;
        this.completedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void fail(String errorMessage) {
        this.status = BackfillStatus.FAILED;
        this.errorMessage = errorMessage;
        this.updatedAt = Instant.now();
    }

    /** 진행률 (0~100). 채널 단위로 계산. */
    public int getProgressPct() {
        if (totalChannels == 0) return 0;
        return (int) ((processedChannels / (double) totalChannels) * 100);
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getSourceAdapterId() { return sourceAdapterId; }
    public Instant getFromDate() { return fromDate; }
    public Instant getToDate() { return toDate; }
    public BackfillStatus getStatus() { return status; }
    public int getTotalChannels() { return totalChannels; }
    public int getProcessedChannels() { return processedChannels; }
    public int getTotalEvents() { return totalEvents; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
