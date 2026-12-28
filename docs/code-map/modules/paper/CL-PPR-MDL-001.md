---
id: CL-PPR-MDL-001
feature: paper
layer: model
file: frontend/src/features/paper/model/paperTypes.ts
reqs: [FR-101]
pattern: Model
---

# CL-PPR-MDL-001 — `paperTypes.ts`

## 1. 책임과 비책임 경계
- **책임:** `docs/api/openapi.yaml`의 `VenueTier`, `PaperSortBy`, `PaperSummary`, `PaperSearchResponse` 프론트엔드 타입 정의.
- **비책임:** API 호출 및 UI 렌더링.

## 2. 공개 계약 및 불변식
- 모든 필드 `readonly`, Keyset 커서(`nextCursor`, `hasNext`) 포함.

## 3. 적용 OOP 패턴 및 선택 근거
- 타 Feature(`dependencytree`)가 `paper/model`만 안전하게 참조할 수 있도록 도메인 타입을 독립 분리했다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-MDL-001`(`treeTypes.ts`)이 `VenueTier`를 import한다.

## 5. 수정 시 에이전트 주의사항
- 필드명 변경 시 `docs/api/openapi.yaml`과 `CL-TRE-MDL-001` 영향을 함께 확인한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-MDL-001`
- **소스 파일:** [`frontend/src/features/paper/model/paperTypes.ts`](../../../../frontend/src/features/paper/model/paperTypes.ts) (`98줄`, `ts`)
- **Bounded Context / Layer:** `paper` / `model`
- **요구사항:** `FR-101`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-CMP-001`](../filterassist/CL-FLT-CMP-001.md) — 자연어 입력 3종 필터 프리셋 추천·Dry-Run·FR-101 적용·자동 완화 이력 패널 (`filterassist/components`)
- [`CL-FLT-HOK-001`](../filterassist/CL-FLT-HOK-001.md) — 자연어 필터 추천 입력·실행·오류 상태 관리 React 훅 (`filterassist/hooks`)
- [`CL-FLT-MDL-001`](../filterassist/CL-FLT-MDL-001.md) — 자연어 필터 추천 3종 프리셋·Dry-Run·자동 완화 이력 타입 정의 (`filterassist/model`)
- [`CL-ING-MDL-001`](../ingestion/CL-ING-MDL-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 Import 요청·응답 타입 정의 (`ingestion/model`)
- [`CL-LNS-MDL-002`](../lens/CL-LNS-MDL-002.md) — Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의 (`lens/model`)
- [`CL-PPR-API-001`](CL-PPR-API-001.md) — 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 클라이언트 (`paper/api`)
- [`CL-PPR-CMP-001`](CL-PPR-CMP-001.md) — 분야 프로파일·동료심사 기본 ON 필터바·신뢰 등급 배지·스크랩 목록 UI 패널 (`paper/components`)
- [`CL-PPR-CMP-002`](CL-PPR-CMP-002.md) — FR-101 고급 필터 입력 폼 및 적용된 프리셋 요약 배지 바 (`paper/components`)
- [`CL-PPR-HOK-001`](CL-PPR-HOK-001.md) — 분야 프로파일·동료심사 기본 ON·프리셋 일괄 적용 및 Keyset 추가 로드 훅 (`paper/hooks`)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)
- [`CL-SHR-HOK-002`](../shared/CL-SHR-HOK-002.md) — localStorage 기반 열람 기록·스크랩·메모·관점/트리 자동 병합 상태 관리 훅 (`shared/hooks`)
- [`CL-SHR-MDL-002`](../shared/CL-SHR-MDL-002.md) — 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기 (`shared/model`)
- [`CL-TRE-CMP-001`](../dependencytree/CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)
- [`CL-TRE-CMP-003`](../dependencytree/CL-TRE-CMP-003.md) — 선택 노드 상세 인스펙터(메타·선행/후속 연결 목록·중심 탐색·관점/스크랩 액션) (`dependencytree/components`)
- [`CL-TRE-HOK-001`](../dependencytree/CL-TRE-HOK-001.md) — 의존성 트리 조회·Dagre 레이아웃·SPC 주경로 및 선택 간선 강조 훅 (`dependencytree/hooks`)
- [`CL-TRE-MDL-001`](../dependencytree/CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/shared/model/researchNotebookExport.test.ts`](../../../../frontend/src/shared/model/researchNotebookExport.test.ts)
<!-- AUTO-INDEX:END -->
