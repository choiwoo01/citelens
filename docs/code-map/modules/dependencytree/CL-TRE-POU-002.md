---
id: CL-TRE-POU-002
feature: dependencytree
layer: port-out
file: backend/src/main/java/com/citelens/dependencytree/application/port/out/DependencyTreeCachePort.java
reqs: [FR-301, NFR-02]
pattern: CachePort
---

# CL-TRE-POU-002 — `DependencyTreeCachePort`

## 1. 책임과 비책임 경계
- **책임:** pruned DAG 결과의 캐시 조회·저장 포트 정의.
- **비책임:** 직렬화/TTL/Redis 예외 처리 세부사항.

## 2. 공개 계약 및 불변식
- `get(seedPaperId, hops, maxNodes)`, `put(seedPaperId, hops, maxNodes, graph)`.

## 3. 적용 OOP 패턴 및 선택 근거
- 캐시 계층 교체 가능성 확보 및 핸들러 테스트 단순화.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-APP-001`이 호출하고 `CL-TRE-AOU-002`가 구현한다.

## 5. 수정 시 에이전트 주의사항
- 캐시 미스·장애 시에도 조회 API는 중단되지 않아야 한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-POU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/port/out/DependencyTreeCachePort.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/port/out/DependencyTreeCachePort.java) (`21줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `port-out`
- **요구사항:** `FR-301`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AOU-002`](CL-TRE-AOU-002.md) — 의존성 트리 서브그래프 Redis JSON 캐시 어댑터(장애 시 Bypass) (`dependencytree/adapter-out`)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
