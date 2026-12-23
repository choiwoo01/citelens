---
trigger: always_on
description: CiteLens AI-Agent-First 객체지향(OOP), 수직 슬라이스·헥사고날 아키텍처, 파일 크기 및 안티패턴 차단 규칙
---

# CiteLens Agent-First OOP & Hexagonal Architecture Rules

이 규칙은 인간 개발자의 편의(보일러플레이트 축소, 거대 파일 통합)가 아니라 **AI 에이전트가 기계적으로 탐색·수정·검증할 때 오류율과 폭발 반경(Blast Radius)을 최소화**하기 위해 강제된다. 모든 프로덕션 코드 작성·수정 시 `PreToolUse` 훅(`pre_write_guard.py`)과 `Stop` 훅, Git `pre-commit` 훅이 본 규칙을 물리적으로 검사한다.

## 1. 수직 슬라이스 + 헥사고날 패키지 구조 (Package-by-Feature)

계층별(`controller/`, `service/`, `repository/`) 전역 패키징을 금지하고, **7개 Bounded Context(Feature)** 아래 수직 슬라이스로 분리한다.

- **허용 Feature 목록 (코드 약어):**
  - `shared` (`SHR`): 초소형 공유 커널(비즈니스 로직 금지)
  - `paper` (`PPR`): `FR-100` 논문 메타데이터·고급 필터·정규화 병합
  - `filterassist` (`FLT`): `FR-200` 자연어 프리셋 추천·Dry-Run·자동 완화
  - `dependencytree` (`TRE`): `FR-300` 2단계 가지치기·사이클 제거·읽기 순서 DAG
  - `lens` (`LNS`): `FR-400` 5축 저자 관점 추출·원문 문장 근거 검증
  - `ingestion` (`ING`): `FR-501` 외부 학술 API Batch 병합·Rate Limit·예산 제어
  - `analysisjob` (`JOB`): `FR-502` Short-Lock/Lease·Outbox·재시도·DLQ

- **Backend 구조 (`backend/src/main/java/com/citelens/<feature>/`):**
  - `domain/` (`DOM`): 순수 Java 21 **전용** (`org.springframework.*`, `jakarta.persistence.*`, `javax.persistence.*`, `org.hibernate.*`, `com.fasterxml.jackson.*`, `io.github.resilience4j.*`, `java.sql.*`, `javax.sql.*` import 전면 금지).
  - `application/port/in/` (`PIN`): 1 UseCase = 1 Interface + 전용 Command/Query/Result `record`.
  - `application/port/out/` (`POU`): Outbound Port 인터페이스(Repository, External API, Cache, `Clock`).
  - `application/service/` (`APP`): **1 UseCase = 1 Handler Class** (공개 메서드 1개만 허용, God Service 금지).
  - `adapter/in/web/` (`AIN`): 얇은 Controller, Request/Response DTO, 명시적 Mapper.
  - `adapter/out/{persistence,external,cache}/` (`AOU`): JPA/JdbcClient 구현체(Domain 모델과 Persistence Entity 분리), 외부 API ACL 어댑터, Redis 어댑터.
  - `config/` (`CFG`): 스프링 빈 조립 전용.

- **Frontend 구조 (`frontend/src/features/<feature>/`):**
  - `model/` (`MDL`): 순수 타입·도메인 상수(`components`, `hooks`, `api` import 금지).
  - `api/` (`API`): HTTP 호출·응답 검증 전용(`components`, `hooks` import 금지).
  - `hooks/` (`HOK`): 상태·비동기 데이터 훅.
  - `components/` (`CMP`): 순수 뷰 컴포넌트(`fetch`/`axios` 직접 호출 금지).

## 2. 단방향 의존성 및 Feature 캡슐화

- `domain` → 상위(`application`, `adapter`, `config`) import 금지.
- `port-in` / `port-out` / `application` → `adapter` import 금지.
- `adapter-in` → `adapter-out`, `application.service` import 금지 (`port-in`·`domain`만 의존).
- `adapter-out` → `adapter-in`, `application.service` import 금지 (`port-out`·`domain`만 의존).
- **타 Feature 접근:** `A != shared`에서 `B != A && B != shared` 참조 시 `domain.*`과 `application.port.in.*`만 허용(`adapter.*`, `application.service.*`, `application.port.out.*` 직접 참조 금지). Frontend는 타 Feature의 `components/`, `api/` 직접 import 금지.

## 3. 강제 채택 패턴 vs 금지 안티패턴

- **필수 채택:**
  1. 불변 Value Object(`record` + 컴팩트 생성자 불변식 검증)
  2. `sealed interface` 기반 상태·결과 타입(예: `Verified | OmittedUnverified`)
  3. 상속 대신 합성(Composition) + `interface` Strategy / Policy / Pipeline-Step
  4. 생성자 주입(`final` 필드) 전용
  5. 명시적 `Mapper` 메서드 및 명시적 SQL/JdbcClient
  6. 시간 의존 로직에 `java.time.Clock` 주입(`Instant.now()` 직접 호출 지양)
- **물리 차단(금지):**
  1. Lombok `@Data`, `@Setter`
  2. 필드 `@Autowired`
  3. `BeanUtils.copyProperties` 등 리플렉션 복사
  4. `domain`/`application` 클래스 상속(`extends`, 예외/에러 제외)
  5. `domain`·`adapter-in`에서의 `@Transactional` 및 외부 I/O 구간 트랜잭션 포함
  6. TypeScript `any` (`: any`, `as any`, `<any>`)
  7. React `components/` 내부 직접 `fetch`/`axios` 호출

## 4. 원자적 크기·복잡도 상한

| 대상 | 최상위 공개 타입 | 권장 / 하드 상한 | 예외 표기 |
| --- | --- | --- | --- |
| Java 프로덕션 파일 | 파일당 **1개** | 200줄 / **250줄** | `@citelens-allow-large: ADR-NNN 사유` |
| TS/TSX 프로덕션 파일 | 단일 모듈 책임 | 180줄 / **220줄** | `@citelens-allow-large: ADR-NNN 사유` |
| 메서드 / 함수 / 파라미터 | 단일 추상화 수준 | 메서드 30줄, 파라미터 5개(`record` 래핑), 중첩 2단계 | 불가피 시 ADR 참조 |

- 상세 요구사항별 패턴 매핑 및 `ArchUnit` 블루프린트: `.agents/skills/agent-coding-workflow/references/oop-patterns-catalog.md`.
