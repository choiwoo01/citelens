---
id: CL-TRE-DOM-004
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/DependencyTreeGraph.java
reqs: [FR-301, FR-302, NFR-02]
pattern: DomainAggregate
---

# CL-TRE-DOM-004 — `DependencyTreeGraph`

## 1. 책임과 비책임 경계
- **책임:** 최종 선행 의존성 DAG 결과(`TreeMeta` 조상 오염 카운트 포함, `TreeNode`, `TreeEdge`)를 불변 구조로 표현한다.
- **비책임:** HTTP 응답 DTO 변환(`CL-TRE-AIN-001` 담당).

## 2. 공개 계약 및 불변식
- `withCacheHit(boolean hit)` 제공. `nodes`, `edges`는 `List.copyOf` 방어 복사.

## 3. 적용 OOP 패턴 및 선택 근거
- 캐시 적중 시 원본 불변 객체를 훼손하지 않고 `cacheHit` 플래그만 교체한다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-APP-001`, `CL-TRE-POU-002`, `CL-TRE-AOU-002`, `CL-TRE-AIN-001`에서 공유.

## 5. 수정 시 에이전트 주의사항
- 필드 추가 시 Redis 캐시 직렬화/역직렬화(`CL-TRE-AOU-002`) 및 `openapi.yaml`을 동기화한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) `TreeEdge` 인용 태도·문맥, `TreeMeta` 절삭 사유·SPC 주 경로 ID 확장 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/DependencyTreeGraph.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/DependencyTreeGraph.java) (`116줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](../paper/CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-TRE-DOM-001`](CL-TRE-DOM-001.md) — 의존성 트리 간선 역할(PRIMARY 트리 골격, CROSS_LINK 보조 교차) 열거형 (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `declared`)
- [`CL-TRE-DOM-007`](CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-001`](CL-TRE-AIN-001.md) — DependencyTreeResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper (`dependencytree/adapter-in`)
- [`CL-TRE-AOU-002`](CL-TRE-AOU-002.md) — 의존성 트리 서브그래프 Redis JSON 캐시 어댑터(장애 시 Bypass) (`dependencytree/adapter-out`)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`)
- [`CL-TRE-DOM-010`](CL-TRE-DOM-010.md) — 가지치기 DAG 대상 Search Path Count(SPC) 위상 DP 주경로(3~5편) 추출기 (`dependencytree/domain`)
- [`CL-TRE-PIN-001`](CL-TRE-PIN-001.md) — 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트 (`dependencytree/port-in`)
- [`CL-TRE-POU-002`](CL-TRE-POU-002.md) — 의존성 트리 서브그래프 Redis 캐시 아웃바운드 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
<!-- AUTO-INDEX:END -->
