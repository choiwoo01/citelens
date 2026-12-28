---
id: CL-LNS-MDL-001
feature: lens
layer: model
file: frontend/src/features/lens/model/lensTypes.ts
reqs: [FR-401, FR-402]
pattern: Model
---

# CL-LNS-MDL-001 — `lensTypes.ts`

## 1. 책임과 비책임 경계
- **책임:** 5축 저자 관점(`PaperLensResponse`), 신뢰도 배지(`LensSourceMode`), 원문 문장 근거(`EvidenceSnippet`) 타입 정의.
- **비책임:** API 호출 및 UI 렌더링.

## 2. 공개 계약 및 불변식
- `LensSourceMode`: `'FULL_TEXT_VERIFIED' | 'ABSTRACT_ONLY'`
- `LensVerificationStatus`: `'VERIFIED' | 'OMITTED_UNVERIFIED'`

## 3. 적용 OOP 패턴 및 선택 근거
- 백엔드 `paper_lenses` 스키마(`CL-LNS-SQL-001`) 및 OpenAPI 계약과 1:1 정렬된 불변 타입.

## 4. 연관 컴포넌트 상호작용
- `v1.0`~`v1.2` `lens` API/UI 컴포넌트가 소비한다.

## 5. 수정 시 에이전트 주의사항
- `prompt_version` 및 `modelName` 필드를 유지해 화면·실험 비교가 가능하게 한다.

## 6. 변경 이력
- `2026-12-28`: Stage 3 (`v2.2`) `EvidenceSnippet.{contextBefore,contextAfter,oaSourceUrl}` 추가 (`NFR-07`)
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-MDL-001`
- **소스 파일:** [`frontend/src/features/lens/model/lensTypes.ts`](../../../../frontend/src/features/lens/model/lensTypes.ts) (`62줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `model`
- **요구사항:** `FR-401`, `FR-402`, `FR-502`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-API-001`](CL-LNS-API-001.md) — 5축 저자 관점 조회·비동기 본문 분석 등록·초록 동기 분석·작업 폴링 클라이언트 (`lens/api`)
- [`CL-LNS-CMP-001`](CL-LNS-CMP-001.md) — 5축 저자 관점 카드·미분석 액션 카드·Evidence Jump 드로어 연동 패널 (`lens/components`)
- [`CL-LNS-CMP-002`](CL-LNS-CMP-002.md) — 원문 문장 전후 문맥 하이라이트 및 안전 OA 링크를 표시하는 Evidence Jump 드로어 (`lens/components`)
- [`CL-LNS-HOK-001`](CL-LNS-HOK-001.md) — 저자 관점 5축 조회(204 무소음)·선택형 자동 초록 분석·본문 비동기 폴링 훅 (`lens/hooks`)
- [`CL-LNS-MDL-002`](CL-LNS-MDL-002.md) — Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의 (`lens/model`)
- [`CL-SHR-HOK-002`](../shared/CL-SHR-HOK-002.md) — localStorage 기반 열람 기록·스크랩·메모·관점/트리 자동 병합 상태 관리 훅 (`shared/hooks`)
- [`CL-SHR-MDL-002`](../shared/CL-SHR-MDL-002.md) — 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기 (`shared/model`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
