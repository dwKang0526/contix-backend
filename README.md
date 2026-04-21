# contix-backend

Contix 백엔드 서버. AI 기반 업무 인수인계 SaaS.

**스택**: Java 21 · Spring Boot 3.3.5 · PostgreSQL 16 · Flyway · Spring Security (JWT)

---

## 로컬 실행

### 사전 준비
- Java 21+
- Docker Desktop
- Maven (또는 IDE 내장 Maven)

### 1. DB 띄우기

```bash
cd contix-backend
docker-compose up -d
```

PostgreSQL 16이 `localhost:5432`에 뜸. DB명/유저/패스워드 모두 `contix`.

### 2. 앱 실행

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

또는 IntelliJ에서 `ContixApplication` 실행 시 VM 옵션에 `-Dspring.profiles.active=local` 추가.

`local` 프로필이면 `application-local.yml`이 적용되어 DB 접속 정보와 더미 시크릿이 자동 세팅됨.

### 3. 동작 확인

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

---

## 환경변수 (prod)

| 변수 | 설명 |
|------|------|
| `DB_URL` | `jdbc:postgresql://host:5432/contix` |
| `DB_USERNAME` | DB 유저명 |
| `DB_PASSWORD` | DB 패스워드 |
| `JWT_SECRET` | HS256 서명 키 (32자 이상 랜덤 문자열) |
| `SLACK_SIGNING_SECRET` | Slack App → Basic Information에서 복사 |
| `SLACK_BOT_TOKEN` | `xoxb-` 로 시작하는 Bot User OAuth Token |

---

## 패키지 구조

```
com.contixlab.contix/
├── adapter/slack/        SlackAdapter, SlackNormalizer, SlackClient
├── api/                  WebhookController
├── domain/
│   ├── timeline/         EventType, RawAdapterEvent, NormalizedEvent,
│   │                     GroupingHint, RawWebhookPayload
│   ├── workitem/         WorkItem, WorkItemStatus, WorkItemStatusMachine
│   └── backfill/         BackfillJob, BackfillStatus
├── engine/               GroupingEngine
└── port/                 ISourceAdapter
```

---

## DB 마이그레이션

Flyway가 앱 시작 시 자동 적용. `ddl-auto: validate` — **JPA로 스키마 수정 금지**.

| 파일 | 내용 |
|------|------|
| `V1__init_schema.sql` | 전체 초기 스키마 (8개 테이블 + RLS + 인덱스) |
| `V2__add_backfill_jobs.sql` | backfill_jobs 테이블 + backfill_status ENUM |

새 마이그레이션 추가 시 파일명 규칙: `V{n}__{설명}.sql`

---

## 이벤트 수집 구조

```
[실시간] Slack Event API
  └─ POST /webhook/slack
      └─ SlackAdapter.handleWebhookEvent(RawWebhookPayload)
          ├─ HMAC 서명 검증 (X-Slack-Signature + X-Slack-Request-Timestamp)
          └─ SlackNormalizer → GroupingEngine

[백필] BackfillJobService (@Async)
  └─ SlackAdapter.backfill(from, to)
      ├─ Slack Web API conversations.history (cursor 페이지네이션)
      ├─ Rate limit: Tier 3 = 50 req/min → 채널당 ~1.2초 간격
      └─ GroupingEngine
```

### ISourceAdapter 인터페이스

```java
void handleWebhookEvent(RawWebhookPayload payload); // 실시간
List<RawAdapterEvent> backfill(Instant from, Instant to); // 백필
Instant getCheckpoint();
void saveCheckpoint(Instant timestamp);
```

> **주의**: `RawWebhookPayload`는 `rawJson` + `slackSignature` + `timestamp` 세트로 전달.
> rawJson만 넘기면 HMAC 검증 불가.

---

## 백필 플랜별 수집 범위

| 플랜 | 최대 범위 |
|------|----------|
| FREE | 90일 (3개월) |
| TEAM | 365일 (1년) |
| BUSINESS | 730일 (2년) |
| ENTERPRISE | 무제한 (`-1`) |

`application.yml`의 `backfill.plan-limits`에서 관리.

---

## WorkItem 상태 전이

```
INITIATED → IN_PROGRESS → PENDING_DECISION → COMPLETED → ARCHIVED
```

`WorkItemStatusMachine`이 허용되지 않는 전이 시도 시 예외 발생.

---

## EventType (8종)

`COMMUNICATION` · `FILE` · `DECISION` · `STATUS` · `MEETING` · `APPROVAL` · `EXTERNAL` · `ISSUE`

> 프론트엔드 `lib/types.ts`의 `EventType`과 항상 동기화 유지.

---

## 주요 설계 원칙

- **Flyway만 DDL 관리** — `ddl-auto: validate`, JPA로 테이블 수정 절대 금지
- **RLS 적용** — 모든 테이블에 `organization_id` 기반 Row Level Security (멀티테넌트)
- **외부 ID 중복 방지** — `timeline_events.external_id` UNIQUE → backfill 재실행해도 중복 삽입 안 됨
- **Slack 서명 검증 필수** — webhook 처리 전 `X-Slack-Signature` HMAC 검증

---

## TODO (미구현)

- [ ] `SlackAdapter.backfill()` — conversations.history API 실제 구현
- [ ] `SlackAdapter.handleWebhookEvent()` — HMAC 서명 검증
- [ ] `BackfillJobService` — `@Async` 잡 실행 + 진행률 업데이트
- [ ] `GroupingEngine` — 룰 기반 WorkItem 할당 (7가지 룰)
- [ ] `WebhookController` — `url_verification` challenge 응답
- [ ] Spring Security JWT 필터 (`SecurityConfig`)
- [ ] `SourceAdapterRepository` — checkpoint 읽기/쓰기
