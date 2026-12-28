---
id: CL-TRE-MDL-001
feature: dependencytree
layer: model
file: frontend/src/features/dependencytree/model/treeTypes.ts
reqs: [FR-301, FR-302]
pattern: Model
---

# CL-TRE-MDL-001 — `treeTypes.ts`

## 1. 책임과 비책임 경계
- **책임:** 선행 의존성 트리 DAG(`TreeMeta`, `TreeNode`, `TreeEdge`, `DependencyTreeResponse`) 타입 정의.
- **비책임:** React Flow 레이아웃 변환 및 HTTP 호출.

## 2. 공개 계약 및 불변식
- `edgeRole`: `'PRIMARY' | 'CROSS_LINK'`
- `TreeMeta`: `retractedAncestorCount`, `concernAncestorCount`, `preprintAncestorCount` 오염 집계 필드 포함
- `TreeNode`: `reviewStatus`, `documentType`, `fwci` 포함

## 3. 적용 OOP 패턴 및 선택 근거
- 타 Feature(`paper`)의 공개 `model/`만 참조해 Feature 캡슐화 규칙을 준수한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-MDL-001`(`DocumentType`, `ReviewStatus`, `VenueTier`)에 의존한다.

## 5. 수정 시 에이전트 주의사항
- `docs/api/openapi.yaml`의 `DependencyTreeResponse` 및 `DependencyTreeResponseDto.java`와 동기화한다.

## 6. 변경 이력
- `2026-12-28`: Stage 3 (`v2.2`) `CitationStance`, `GraphTruncationReason`, `mainPathPaperIds`, `RelatedWorksResponse`, `RetractionImpactResponse` 타입 추가 (`FR-303`, `FR-304`)
- `2026-12-23`: `v1.1` 오염 경고 집계·동료심사 상태·FWCI 필드 동기화
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-MDL-001`
- **소스 파일:** [`frontend/src/features/dependencytree/model/treeTypes.ts`](../../../../frontend/src/features/dependencytree/model/treeTypes.ts) (`124줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `model`
- **요구사항:** `FR-301`, `FR-302`, `FR-303`, `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)
- [`CL-SHR-HOK-002`](../shared/CL-SHR-HOK-002.md) — localStorage 기반 열람 기록·스크랩·메모·관점/트리 자동 병합 상태 관리 훅 (`shared/hooks`)
- [`CL-SHR-MDL-002`](../shared/CL-SHR-MDL-002.md) — 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기 (`shared/model`)
- [`CL-TRE-API-001`](CL-TRE-API-001.md) — 의존성 트리 DAG·연관 논문·철회 폭발 반경 조회 REST 클라이언트 (`dependencytree/api`)
- [`CL-TRE-CMP-001`](CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)
- [`CL-TRE-CMP-002`](CL-TRE-CMP-002.md) — 의존성 트리 방향 설명·시각 범례·접이식 사용 가이드 컴포넌트 (`dependencytree/components`)
- [`CL-TRE-CMP-003`](CL-TRE-CMP-003.md) — 선택 노드 상세 인스펙터(메타·선행/후속 연결 목록·중심 탐색·관점/스크랩 액션) (`dependencytree/components`)
- [`CL-TRE-CMP-004`](CL-TRE-CMP-004.md) — 선택 간선의 지지·반박·언급 입장 및 Semantic Scholar 인용 문맥 카드 (`dependencytree/components`)
- [`CL-TRE-CMP-005`](CL-TRE-CMP-005.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 패널 (`dependencytree/components`)
- [`CL-TRE-HOK-001`](CL-TRE-HOK-001.md) — 의존성 트리 조회·Dagre 레이아웃·SPC 주경로 및 선택 간선 강조 훅 (`dependencytree/hooks`)
- [`CL-TRE-HOK-002`](CL-TRE-HOK-002.md) — 의존성 트리 브라우저형 이전/다음 탐색 스택 및 경로 브레드크럼 훅 (`dependencytree/hooks`)
- [`CL-TRE-HOK-003`](CL-TRE-HOK-003.md) — Co-citation/Bibliographic Coupling 연관 논문 조회 및 AbortController 정리 훅 (`dependencytree/hooks`)
- [`CL-TRE-HOK-004`](CL-TRE-HOK-004.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 조회 및 AbortController 정리 훅 (`dependencytree/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/components/TreeEdgeContextCard.test.tsx`](../../../../frontend/src/features/dependencytree/components/TreeEdgeContextCard.test.tsx)
<!-- AUTO-INDEX:END -->
