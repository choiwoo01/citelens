---
id: CL-LNS-CMP-002
feature: lens
layer: components
file: frontend/src/features/lens/components/EvidenceJumpDrawer.tsx
reqs: [FR-402, NFR-07]
pattern: PresentationalComponent
---

# CL-LNS-CMP-002 — `EvidenceJumpDrawer`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 선택한 인용 근거 문장의 전후 문맥(`contextBefore`/`contextAfter`), `<mark>` 하이라이트, 매칭 점수, 엄격 검증된 OA 외부 링크(`target="_blank" rel="noopener noreferrer"`)를 접근 가능한 드로어로 렌더링한다.
- **비책임 (Does NOT Own):** 원문 파싱 및 근거 검증 점수 계산.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `getSafeExternalUrl`은 `new URL()`로 `http:`/`https:` 스킴, 비공백 host, userinfo 부재, 제어문자/공백 부재를 검사해 `javascript:`/`data:` URL을 차단한다.
- `Escape` 키 및 배경/닫기 버튼 클릭 시 `onClose()`를 호출한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `PaperLensPanel.tsx`의 `220줄` 상한을 유지하면서 XSS·탭내빙 방어 로직을 단일 컴포넌트에 응집시켰다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-CMP-001`(`PaperLensPanel`)이 근거 버튼 클릭 시 마운트한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `dangerouslySetInnerHTML` 사용 금지, 외부 URL 검증 완화 금지.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`FR-402`, `NFR-07`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-CMP-002`
- **소스 파일:** [`frontend/src/features/lens/components/EvidenceJumpDrawer.tsx`](../../../../frontend/src/features/lens/components/EvidenceJumpDrawer.tsx) (`127줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `components`
- **요구사항:** `FR-402`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-MDL-001`](CL-LNS-MDL-001.md) — 저자 관점 5축, 원문 문장 근거 검증(Evidence Jump 문맥·OA URL 포함), 작업 상태 타입 (`lens/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-CMP-001`](CL-LNS-CMP-001.md) — 5축 저자 관점 카드·미분석 액션 카드·Evidence Jump 드로어 연동 패널 (`lens/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/lens/components/EvidenceJumpDrawer.test.tsx`](../../../../frontend/src/features/lens/components/EvidenceJumpDrawer.test.tsx)
- [`frontend/src/features/lens/components/PaperLensPanel.test.tsx`](../../../../frontend/src/features/lens/components/PaperLensPanel.test.tsx)
<!-- AUTO-INDEX:END -->
