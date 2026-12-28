---
id: CL-TRE-DOM-005
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/DependencyTreePruner.java
reqs: [FR-301, FR-302, NFR-02, NFR-04]
pattern: DomainPolicy
---

# CL-TRE-DOM-005 — `DependencyTreePruner`

## 1. 책임과 비책임 경계
- **책임:** SRS §5.3의 Phase 2·3 알고리즘(시드 맥락 재가중치, 전순서 사이클 제거, `maxNodes` 절삭, `PRIMARY`/`CROSS_LINK` 분리, 읽기 순서 `readingOrderRank`, 조상 `RETRACTED`/`CONCERN_FLAGGED`/`PREPRINT` 오염 집계)을 순수 Java로 수행한다.
- **비책임:** DB CTE 조회 및 Redis 캐시 관리.

## 2. 공개 계약 및 불변식
- 반환 그래프의 순환 `0건`(엄격 DAG), `totalNodes <= maxNodes`, 시드는 항상 `depth=0` 및 최고 `readingOrderRank`.

## 3. 적용 OOP 패턴 및 선택 근거
- 인프라 의존성 0건의 순수 Domain Policy로 `DependencyTreePrunerUnitTest`에서 결정론적 검증이 가능하다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-CFG-001`이 빈 등록하고 `CL-TRE-APP-001`이 호출한다.

## 5. 수정 시 에이전트 주의사항
- `retractedAncestorCount`/`concernAncestorCount`/`preprintAncestorCount` 집계에서 시드 자신(`paperId == seed.paperId()`)은 제외한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) 절삭 사유(`GraphTruncationReason`) 집계 및 `MainPathAnalyzer` SPC 결과 연결 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/DependencyTreePruner.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/DependencyTreePruner.java) (`243줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-TRE-DOM-001`](CL-TRE-DOM-001.md) — 의존성 트리 간선 역할(PRIMARY 트리 골격, CROSS_LINK 보조 교차) 열거형 (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-002`](CL-TRE-DOM-002.md) — DB 재귀 CTE 1차 추출 후보 인용 간선 불변 record (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-003`](CL-TRE-DOM-003.md) — DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-009`](CL-TRE-DOM-009.md) — 의존성 트리 CTE·가지치기 종료 및 절삭 사유 열거형 (`dependencytree/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-CFG-001`](CL-TRE-CFG-001.md) — DependencyTreePruner 도메인 정책 빈 조립 (`dependencytree/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
<!-- AUTO-INDEX:END -->
