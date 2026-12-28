---
id: CL-SHR-CMP-001
feature: shared
layer: components
file: frontend/src/App.tsx
reqs: [NFR-06, FR-101, FR-201, FR-301, FR-401]
pattern: PresentationalComponent
---

# CL-SHR-CMP-001 — `App.tsx`

## 1. 책임과 비책임 경계
- **책임:** `v1.1` 통합 셸 — 백엔드 런타임 메타 + `FilterAssistPanel` + `PaperSearchPanel` + `PaperLensPanel` + `DependencyTreePanel` 조합 및 `selectedPaperId` 공유.
- **비책임:** 직접 HTTP 호출(`fetch`/`axios` 금지).

## 2. 공개 계약 및 불변식
- `useSystemMeta()` 반환 상태(`loading`, `errorMessage`, `data`)에 따라 결정론적으로 UI를 렌더링한다.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 뷰 컴포넌트 분리로 에이전트가 UI 변경 시 API/네트워크 코드를 건드리지 않게 한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-HOK-001`을 소비하고 `CL-SHR-CFG-004`(`main.tsx`)가 마운트한다.

## 5. 수정 시 에이전트 주의사항
- `components/` 내부 직접 `fetch`/`axios` 호출은 `PreToolUse` 훅이 즉시 차단한다.

## 6. 변경 이력
- `2026-12-28`: Stage 4 (`v2.3`) `PaperImportBar`·`DiffLensPanel`·`AuthorTrajectoryPanel` 및 비교 바구니(최대 5편) 상태 통합
- `2026-12-28`: Stage 3 (`v2.2`) `AppHeader`/`AppFooter`/`useUrlDeepLink` 분리 및 `RelatedWorksPanel`/`RetractionImpactPanel` 통합
- `2026-12-23`: `v1.1` `FilterAssistPanel`·`DependencyTreePanel` 통합
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CMP-001`
- **소스 파일:** [`frontend/src/App.tsx`](../../../../frontend/src/App.tsx) (`200줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `components`
- **요구사항:** `FR-101`, `FR-103`, `FR-201`, `FR-301`, `FR-303`, `FR-304`, `FR-401`, `FR-403`, `FR-404`, `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-CMP-001`](../filterassist/CL-FLT-CMP-001.md) — 자연어 입력 3종 필터 프리셋 추천·Dry-Run·FR-101 적용·자동 완화 이력 패널 (`filterassist/components`, `code_import`)
- [`CL-ING-CMP-001`](../ingestion/CL-ING-CMP-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 유입 입력 바 및 SSRF 차단·결과 배너 컴포넌트 (`ingestion/components`, `code_import`)
- [`CL-LNS-CMP-001`](../lens/CL-LNS-CMP-001.md) — 5축 저자 관점 카드·미분석 액션 카드·Evidence Jump 드로어 연동 패널 (`lens/components`, `code_import`)
- [`CL-LNS-CMP-003`](../lens/CL-LNS-CMP-003.md) — 다중 논문(2~5편) 5축 비교 매트릭스·합의/상충/연구 공백 종합·Outbox 일괄 큐잉 패널 (`lens/components`, `code_import`)
- [`CL-LNS-CMP-004`](../lens/CL-LNS-CMP-004.md) — 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 저자 선택·연대기 타임라인·검증 근거 패널 (`lens/components`, `code_import`)
- [`CL-PPR-CMP-001`](../paper/CL-PPR-CMP-001.md) — 분야 프로파일·동료심사 기본 ON 필터바·신뢰 등급 배지·스크랩 목록 UI 패널 (`paper/components`, `code_import`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)
- [`CL-SHR-CMP-002`](CL-SHR-CMP-002.md) — 열람/스크랩 연구 노트 패널(필터 맥락·메모·Markdown/BibTeX 복사·MD/CSV/JSON 다운로드) (`shared/components`, `code_import`)
- [`CL-SHR-CMP-003`](CL-SHR-CMP-003.md) — CiteLens v2.3 상단 브랜드 헤더 및 백엔드 런타임 메타 상태 카드 (`shared/components`, `code_import`)
- [`CL-SHR-CMP-004`](CL-SHR-CMP-004.md) — Semantic Scholar 필수 출처 링크 및 다중 학술 메타데이터 출처 고지 푸터 (`shared/components`, `code_import`)
- [`CL-SHR-HOK-001`](CL-SHR-HOK-001.md) — 시스템 메타 정보 조회 상태(loading/data/error) 관리 React 훅 (`shared/hooks`, `code_import`)
- [`CL-SHR-HOK-002`](CL-SHR-HOK-002.md) — localStorage 기반 열람 기록·스크랩·메모·관점/트리 자동 병합 상태 관리 훅 (`shared/hooks`, `code_import`)
- [`CL-SHR-HOK-003`](CL-SHR-HOK-003.md) — URL 쿼리 파라미터(?paperId=) 기반 논문 딥링크 초기 파싱 및 동기화 훅 (`shared/hooks`, `code_import`)
- [`CL-SHR-MDL-003`](CL-SHR-MDL-003.md) — 연구 노트 Markdown·BibTeX·CSV(UTF-8 BOM)·JSON 순수 직렬화 내보내기 유틸 (`shared/model`, `code_import`)
- [`CL-TRE-CMP-001`](../dependencytree/CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`, `code_import`)
- [`CL-TRE-CMP-005`](../dependencytree/CL-TRE-CMP-005.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 패널 (`dependencytree/components`, `code_import`)
- [`CL-TRE-CMP-006`](../dependencytree/CL-TRE-CMP-006.md) — 기준 논문의 하위 1~3홉 인용 폭발 반경(Blast Radius) 분석 패널 (`dependencytree/components`, `code_import`)
- [`CL-TRE-MDL-001`](../dependencytree/CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CFG-004`](CL-SHR-CFG-004.md) — React 18 애플리케이션 루트 마운트 진입점 (`shared/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/App.test.tsx`](../../../../frontend/src/App.test.tsx)
<!-- AUTO-INDEX:END -->
