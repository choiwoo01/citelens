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
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-LNS-AIN-003`](../lens/CL-LNS-AIN-003.md) — 저자 관점 5축 조회 및 초록 기반 분석 실행(v1.0 Baseline) REST 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — paper_lenses JSONB 및 analysis_jobs 완료 레코드 영속·조회 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-001`](../lens/CL-LNS-APP-001.md) — 저장된 저자 관점 조회 유스케이스 핸들러 (`lens/application`)
- [`CL-LNS-APP-002`](../lens/CL-LNS-APP-002.md) — 멱등 확인 및 외부 LLM 호출(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-DOM-004`](../lens/CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`)
- [`CL-LNS-DOM-005`](../lens/CL-LNS-DOM-005.md) — 초록 기반 관점 추출용 논문 입력 스냅샷 record (동료심사 상태 포함) (`lens/domain`)
- [`CL-LNS-PIN-001`](../lens/CL-LNS-PIN-001.md) — 저장된 저자 관점 5축 결과 조회 유스케이스 포트 (`lens/port-in`)
- [`CL-LNS-PIN-002`](../lens/CL-LNS-PIN-002.md) — 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트 (`lens/port-in`)
- [`CL-LNS-POU-001`](../lens/CL-LNS-POU-001.md) — 저자 관점 및 완료 작업 레코드 영속화 포트 (`lens/port-out`)
- [`CL-LNS-POU-002`](../lens/CL-LNS-POU-002.md) — 관점 추출용 논문 초록 스냅샷 조회 포트 (`lens/port-out`)
- [`CL-PPR-AOU-001`](../paper/CL-PPR-AOU-001.md) — 동료심사 Partial Index·FWCI·Topics 및 Keyset 커서 기반 명시적 SQL 검색 어댑터 (`paper/adapter-out`)
- [`CL-PPR-DOM-010`](../paper/CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`)
- [`CL-TRE-AIN-002`](../dependencytree/CL-TRE-AIN-002.md) — 선행 의존성 트리 DAG 및 오염 경고 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-APP-001`](../dependencytree/CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-PIN-001`](../dependencytree/CL-TRE-PIN-001.md) — 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트 (`dependencytree/port-in`)
- [`CL-TRE-POU-001`](../dependencytree/CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java)
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
