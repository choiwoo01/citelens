---
id: CL-PPR-DOM-020
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/PaperSearchMode.java
reqs: [FR-101, NFR-05]
pattern: DomainEnum
---

# CL-PPR-DOM-020 — `PaperSearchMode`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 논문 검색 실행 모드(`LEXICAL`, `HYBRID_RRF`, `LEXICAL_FALLBACK`) 상태를 명시적으로 표현한다.
- **비책임 (Does NOT Own):** 폴백 정책 결정 및 HTTP 직렬화.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 허용 값: `LEXICAL`, `HYBRID_RRF`, `LEXICAL_FALLBACK`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 문자열 매직 리터럴 대신 열거형으로 계약 드리프트와 프론트엔드 배지 매핑 오류를 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-PIN-001`, `CL-PPR-APP-001`, `CL-PPR-AIN-001`, `openapi.yaml` `PaperSearchResponse.searchMode`와 1:1 매핑된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 열거값 추가·변경 시 `openapi.yaml`과 `frontend/src/features/paper/model/paperTypes.ts`를 함께 수정한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` 검색 모드 열거형 최초 작성 (`FR-101`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-020`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/PaperSearchMode.java`](../../../../backend/src/main/java/com/citelens/paper/domain/PaperSearchMode.java) (`17줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AIN-001`](CL-PPR-AIN-001.md) — 논문 검색 응답 OpenAPI 1:1 매핑 DTO(searchMode 포함) 및 명시적 Mapper (`paper/adapter-in`)
- [`CL-PPR-APP-001`](CL-PPR-APP-001.md) — 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러 (`paper/application`)
- [`CL-PPR-PIN-001`](CL-PPR-PIN-001.md) — 고급 필터 및 Keyset 페이징 논문 검색 유스케이스 포트 (`paper/port-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
