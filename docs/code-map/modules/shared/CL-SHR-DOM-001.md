---
id: CL-SHR-DOM-001
feature: shared
layer: domain
file: backend/src/main/java/com/citelens/shared/domain/PaperId.java
reqs: [SHARED]
pattern: ValueObject
---

# CL-SHR-DOM-001 — `PaperId`

## 1. 책임과 비책임 경계
- **책임:** 정규화 논문 PK(`long`)가 항상 양수(`> 0`)임을 컴팩트 생성자에서 강제한다.
- **비책임:** DOI/arXiv 등 외부 식별자 정규화(`paper`/`ingestion` 담당).

## 2. 공개 계약 및 불변식
- `public record PaperId(long value)` — `value <= 0` 시 `IllegalArgumentException` 발생.

## 3. 적용 OOP 패턴 및 선택 근거
- Java 21 불변 `record` Value Object로 원시 `long` 파라미터 오용(예: `citing` vs `cited` 순서 실수)을 줄인다.

## 4. 연관 컴포넌트 상호작용
- `paper`, `dependencytree`, `lens`, `analysisjob` 도메인 전반에서 공유된다.

## 5. 수정 시 에이전트 주의사항
- `domain` 순수 Java 원칙 준수(외부 프레임워크 import 금지).

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-DOM-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/domain/PaperId.java`](../../../../backend/src/main/java/com/citelens/shared/domain/PaperId.java) (`19줄`, `java`)
- **Bounded Context / Layer:** `shared` / `domain`
- **요구사항:** `SHARED`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-004`](../filterassist/CL-FLT-AOU-004.md) — Dry-Run 샘플 논문 ResultSet을 PaperSummaryView로 명시적 매핑하는 행 매퍼 (`filterassist/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — paper_external_ids 배치 매칭 및 citation_edges 문맥·입장 비파괴 갱신 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-002`](../ingestion/CL-ING-APP-002.md) — 외부 S2 문맥 조회(트랜잭션 분리)·입장 분류·citation_edges 갱신 오케스트레이션 핸들러 (`ingestion/application`)
- [`CL-ING-APP-003`](../ingestion/CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)
- [`CL-ING-PIN-002`](../ingestion/CL-ING-PIN-002.md) — 단일 논문 대상 Semantic Scholar 인용 문맥·입장 보강 유스케이스 포트 (`ingestion/port-in`)
- [`CL-ING-POU-007`](../ingestion/CL-ING-POU-007.md) — 논문 식별자 조회 및 citation_edges 문맥·입장 배치 갱신 영속 포트 (`ingestion/port-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터 (`analysisjob/adapter-out`)
- [`CL-JOB-DOM-003`](../analysisjob/CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`)
- [`CL-JOB-PIN-001`](../analysisjob/CL-JOB-PIN-001.md) — 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트 (`analysisjob/port-in`)
- [`CL-JOB-POU-001`](../analysisjob/CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`)
- [`CL-LNS-AIN-003`](../lens/CL-LNS-AIN-003.md) — 저자 관점 5축 조회·본문 비동기 Outbox 등록(202)·초록 동기 분석(200) 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-AIN-007`](../lens/CL-LNS-AIN-007.md) — 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회·생성 REST 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — Diff Lens 단일 배치 조회 및 lens_comparisons JSONB 캐시 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 저자 목록(EXISTS 최적화)·동료심사 대표 분석 논문(id DESC)·author_trajectories 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-001`](../lens/CL-LNS-APP-001.md) — 저장된 저자 관점 조회 유스케이스 핸들러 (`lens/application`)
- [`CL-LNS-APP-002`](../lens/CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-APP-004`](../lens/CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)
- [`CL-LNS-APP-005`](../lens/CL-LNS-APP-005.md) — 논문 소속 저자 목록 조회 핸들러 (`lens/application`)
- [`CL-LNS-DOM-004`](../lens/CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`)
- [`CL-LNS-DOM-005`](../lens/CL-LNS-DOM-005.md) — 초록 기반 관점 추출용 논문 입력 스냅샷 record (동료심사 상태 포함) (`lens/domain`)
- [`CL-LNS-DOM-006`](../lens/CL-LNS-DOM-006.md) — 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델 (`lens/domain`)
- [`CL-LNS-DOM-009`](../lens/CL-LNS-DOM-009.md) — 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함) (`lens/domain`)
- [`CL-LNS-DOM-010`](../lens/CL-LNS-DOM-010.md) — 다중 논문 5축 비교 매트릭스(Diff Lens) 불변 모델, 버전 포함 SHA-256 해시 및 ID/바이트 정제기 (`lens/domain`)
- [`CL-LNS-PIN-001`](../lens/CL-LNS-PIN-001.md) — 저장된 저자 관점 5축 결과 조회 유스케이스 포트 (`lens/port-in`)
- [`CL-LNS-PIN-002`](../lens/CL-LNS-PIN-002.md) — 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트 (`lens/port-in`)
- [`CL-LNS-PIN-003`](../lens/CL-LNS-PIN-003.md) — 본문 파싱·원문 근거 검증(>=0.90)·1회 축 재시도 기반 저자 관점 실행 포트 (`lens/port-in`)
- [`CL-LNS-PIN-005`](../lens/CL-LNS-PIN-005.md) — 단일 논문 소속 저자 목록 및 분석 완료 논문 수 조회 인바운드 포트 (`lens/port-in`)
- [`CL-LNS-POU-001`](../lens/CL-LNS-POU-001.md) — 저자 관점 및 완료 작업 레코드 영속화 포트 (`lens/port-out`)
- [`CL-LNS-POU-002`](../lens/CL-LNS-POU-002.md) — 관점 추출용 논문 초록 및 본문 후보 메타 스냅샷 조회 포트 (`lens/port-out`)
- [`CL-LNS-POU-005`](../lens/CL-LNS-POU-005.md) — Diff Lens 배치 메타/관점 조회 및 SHA-256 종합 캐시 영속 포트 (`lens/port-out`)
- [`CL-LNS-POU-007`](../lens/CL-LNS-POU-007.md) — 저자 프로필·대표 분석 논문(2~6편)·궤적 영속 아웃바운드 포트 (`lens/port-out`)
- [`CL-PPR-AOU-003`](../paper/CL-PPR-AOU-003.md) — pgvector Partial HNSW 코사인 거리 기반 Top-K 검색 및 임베딩 저장 어댑터 (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](../paper/CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`)
- [`CL-PPR-APP-004`](../paper/CL-PPR-APP-004.md) — 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-DOM-010`](../paper/CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`)
- [`CL-PPR-PIN-004`](../paper/CL-PPR-PIN-004.md) — 단일 논문 미생성 pgvector 임베딩 생성 인바운드 포트(타 Feature 공개 경계) (`paper/port-in`)
- [`CL-PPR-POU-003`](../paper/CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`)
- [`CL-TRE-AIN-002`](../dependencytree/CL-TRE-AIN-002.md) — 선행 의존성 트리 DAG 및 오염 경고 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-AIN-004`](../dependencytree/CL-TRE-AIN-004.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-AIN-006`](../dependencytree/CL-TRE-AIN-006.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 정밀 절삭 감지 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — statement_timeout(400ms) 가드 기반 Co-citation·Bibliographic Coupling 연관 논문 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — statement_timeout(1s)·truncated 가드 기반 FORWARD 1~3홉 철회 영향 반경(<=100편) 집계 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-APP-001`](../dependencytree/CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-APP-002`](../dependencytree/CL-TRE-APP-002.md) — Redis 30분 캐시 및 타임아웃 가드 기반 연관 논문 추천 핸들러 (`dependencytree/application`)
- [`CL-TRE-APP-003`](../dependencytree/CL-TRE-APP-003.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 분석 핸들러 (`dependencytree/application`)
- [`CL-TRE-PIN-001`](../dependencytree/CL-TRE-PIN-001.md) — 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트 (`dependencytree/port-in`)
- [`CL-TRE-PIN-002`](../dependencytree/CL-TRE-PIN-002.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 유스케이스 포트 (`dependencytree/port-in`)
- [`CL-TRE-PIN-003`](../dependencytree/CL-TRE-PIN-003.md) — 철회·우려 논문 하위 영향 반경 조회 유스케이스 포트 (`dependencytree/port-in`)
- [`CL-TRE-POU-001`](../dependencytree/CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`)
- [`CL-TRE-POU-003`](../dependencytree/CL-TRE-POU-003.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 포트 (`dependencytree/port-out`)
- [`CL-TRE-POU-005`](../dependencytree/CL-TRE-POU-005.md) — 철회·우려 논문 하위 1~3홉 폭발 반경(FORWARD CTE) 조회 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java)
- [`backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarCitationContextIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarCitationContextIntegrationTest.java)
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
- [`backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
