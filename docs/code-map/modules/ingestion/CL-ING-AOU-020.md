---
id: CL-ING-AOU-020
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexAbstractReconstructor.java
reqs: [FR-102, FR-103]
pattern: ExplicitMapper
---

# CL-ING-AOU-020 — OpenAlex abstract_inverted_index 역색인 초록 복원 헬퍼

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OpenAlex `abstract_inverted_index` JSON 객체를 최대 2,000단어 상한 내에서 원문 초록 문자열로 복원한다.
- **비책임 (Does NOT Own):** 논문 식별자·신뢰성 신호·저자 매핑(`OpenAlexWorkMapper` 담당).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `String reconstruct(JsonNode inverted)`
- **불변식:** `maxIdx < 0` 또는 `maxIdx > 2000`이면 `null` 반환(메모리 고갈 방어).

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ExplicitMapper
- **선택 이유:** `OpenAlexWorkMapper`(기존 244줄)의 크기 상한 여유를 확보하고 단일 책임을 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `OpenAlexWorkMapper`가 초록 복원을 위임한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `MAX_ABSTRACT_WORDS` 상한을 무제한으로 해제하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: CP1 적대적 감사 `F-19` 조치로 분리 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-020`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexAbstractReconstructor.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexAbstractReconstructor.java) (`53줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-103`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-004`](CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
