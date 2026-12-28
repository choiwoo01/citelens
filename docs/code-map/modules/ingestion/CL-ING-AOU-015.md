---
id: CL-ING-AOU-015
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexAuthorExtractor.java
reqs: [FR-103, FR-404]
pattern: ExplicitMapper
---

# CL-ING-AOU-015 — OpenAlex `authorships` JSON 배열에서 정규화 저자 목록(최대 20명) 추출기

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OpenAlex `authorships` JSON 배열에서 정규화 저자 목록(최대 20명) 추출기
- **비책임 (Does NOT Own):** DB 저장 및 궤적 분석

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `List<PaperAuthorDraft> extract(JsonNode authorshipsNode)`
- **불변식 (Invariants):** `^A[0-9]{1,32}$` 검증, 중복 저자 제거, 순번 `1..20` 유지.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ExplicitMapper
- **선택 이유:** `OpenAlexWorkMapper` 250줄 상한을 지키기 위해 저자 추출 책임을 분리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, FR-404)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-015`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexAuthorExtractor.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexAuthorExtractor.java) (`69줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-103`, `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-021`](../paper/CL-PPR-DOM-021.md) — OpenAlex 저자 메타데이터 및 논문 내 저자 순번 정규화 불변 값 객체 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-004`](CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
