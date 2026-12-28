---
id: CL-TRE-API-001
feature: dependencytree
layer: api
file: frontend/src/features/dependencytree/api/treeApi.ts
reqs: [FR-301, FR-302, NFR-02]
pattern: ApiClient
---

# CL-TRE-API-001 — `treeApi.ts`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `GET /api/v1/papers/{paperId}/dependency-tree` REST 호출을 캡슐화한다.
- **비책임 (Does NOT Own):** Dagre 레이아웃 계산 및 React 상태 관리.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `fetchDependencyTree(paperId, hops, maxNodes, signal?)`
- **불변식 (Invariants):** 기본 `hops=3`, `maxNodes=30`.
- **실패 / 예외 정책:** HTTP/네트워크 오류 시 `ApiError` reject.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ApiClient
- **선택 이유:** `CL-TRE-AIN-002`와 `@citelens-endpoints` 크로스스택 자동 링크를 연결한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-SHR-API-001`, `CL-TRE-MDL-001`을 사용해 `CL-TRE-HOK-001`에 응답을 전달한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `components/`나 `hooks/`를 import하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-301`, `FR-302`, `NFR-02`)
- `2026-12-28`: Stage 3 (`v2.2`) `fetchRelatedWorks`·`fetchRetractionImpact` 클라이언트 추가 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-API-001`
- **소스 파일:** [`frontend/src/features/dependencytree/api/treeApi.ts`](../../../../frontend/src/features/dependencytree/api/treeApi.ts) (`60줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `api`
- **요구사항:** `FR-301`, `FR-302`, `FR-303`, `FR-304`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-HOK-001`](CL-TRE-HOK-001.md) — 의존성 트리 조회·Dagre 레이아웃·SPC 주경로 및 선택 간선 강조 훅 (`dependencytree/hooks`)
- [`CL-TRE-HOK-003`](CL-TRE-HOK-003.md) — Co-citation/Bibliographic Coupling 연관 논문 조회 및 AbortController 정리 훅 (`dependencytree/hooks`)
- [`CL-TRE-HOK-004`](CL-TRE-HOK-004.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 조회 및 AbortController 정리 훅 (`dependencytree/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-TRE-AIN-002`](CL-TRE-AIN-002.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/dependency-tree` (`dependencytree/adapter-in`)
- [`CL-TRE-AIN-004`](CL-TRE-AIN-004.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/related-works` (`dependencytree/adapter-in`)
- [`CL-TRE-AIN-006`](CL-TRE-AIN-006.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/retraction-impact` (`dependencytree/adapter-in`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
