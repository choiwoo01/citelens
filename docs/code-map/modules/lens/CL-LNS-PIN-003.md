---
id: CL-LNS-PIN-003
feature: lens
layer: port-in
file: backend/src/main/java/com/citelens/lens/application/port/in/RunFullTextLensUseCase.java
reqs: [FR-401, FR-402, NFR-04]
pattern: InboundPort
---

# CL-LNS-PIN-003 — RunFullTextLensUseCase

## 1. 책임과 비책임 경계
- **책임:** `analysisjob` 워커가 `lens` 내부에 결합되지 않고 본문 근거 검증 분석을 실행할 수 있는 공개 인바운드 포트.
- **비책임:** Outbox 폴링, Lease, DLQ 상태 관리는 `analysisjob`이 소유한다.

## 2. 공개 계약 및 불변식
- `ExecutionOutcome run(Command)`: `partial` 플래그는 `omittedAxes` 비공백 또는 `ABSTRACT_ONLY` 강등 시 `true`.

## 3. 적용 OOP 패턴 및 선택 근거
- Feature 간 `port-in`만 공개해 `ArchUnit` `noCrossFeatureInternalAccess`를 준수한다.

## 4. 연관 컴포넌트 상호작용
- `ProcessOutboxBatchHandler`가 호출하고 `RunFullTextLensHandler`가 구현한다.

## 5. 수정 시 에이전트 주의사항
- 시그니처 변경 시 `analysisjob` 소비자를 함께 검증한다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-401`, `FR-402`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-PIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/port/in/RunFullTextLensUseCase.java`](../../../../backend/src/main/java/com/citelens/lens/application/port/in/RunFullTextLensUseCase.java) (`22줄`, `java`)
- **Bounded Context / Layer:** `lens` / `port-in`
- **요구사항:** `FR-401`, `FR-402`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-APP-003`](../analysisjob/CL-JOB-APP-003.md) — Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러 (`analysisjob/application`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
