---
id: CL-TRE-DOM-009
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/GraphTruncationReason.java
reqs: [FR-301, FR-302, FR-303]
pattern: ValueEnum
---

# CL-TRE-DOM-009 — GraphTruncationReason

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 의존성 트리 CTE·가지치기 종료 및 절삭 사유(`COMPLETE`, `DEPTH_LIMIT`, `HUB_PRUNED`, `MAX_NODES_CAP`, `CYCLE_REMOVED`) 정의.
- **비책임 (Does NOT Own):** 사유 판별 로직(`DependencyTreePruner`, `JdbcCitationSubgraphAdapter`).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 5개 열거 상수로 `openapi.yaml` `TreeMeta.truncationReasons` enum과 1:1 일치한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 불리언 플래그 조합 대신 명시적 열거 사유 목록으로 그래프 절삭 투명성을 제공한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `DependencyTreePruner`가 `TreeMeta.truncationReasons`를 채운다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 신규 사유 추가 시 `openapi.yaml` 및 프론트엔드 타입을 동기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-301`, `FR-302`, `FR-303`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/GraphTruncationReason.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/GraphTruncationReason.java) (`19줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`, `FR-302`, `FR-303`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
