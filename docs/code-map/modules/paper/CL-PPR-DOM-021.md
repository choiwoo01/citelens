---
id: CL-PPR-DOM-021
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/PaperAuthorDraft.java
reqs: [FR-103, FR-404]
pattern: ValueObject
---

# CL-PPR-DOM-021 — OpenAlex 저자 식별자·표시명·ORCID·저자 순번 불변 값 객체

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OpenAlex 저자 식별자·표시명·ORCID·저자 순번 불변 값 객체
- **비책임 (Does NOT Own):** 저자 관점 진화 궤적 생성 또는 DB 영속화

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `PaperAuthorDraft(openAlexAuthorId, displayName, orcid, position, corresponding)`
- **불변식 (Invariants):** `openAlexAuthorId`·`displayName` 공백 금지, `position >= 1`, `displayName <= 300자`, `orcid <= 64자`.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ValueObject (`record`)
- **선택 이유:** 수집 단계에서 스키마 제약(`V7` `authors`, `paper_authors`)을 도메인 경계에서 선행 검증한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, FR-404)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-021`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/PaperAuthorDraft.java`](../../../../backend/src/main/java/com/citelens/paper/domain/PaperAuthorDraft.java) (`45줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-103`, `FR-404`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-015`](../ingestion/CL-ING-AOU-015.md) — OpenAlex authorships JSON에서 정규화 저자 목록(최대 20명) 추출기 (`ingestion/adapter-out`)
- [`CL-ING-AOU-016`](../ingestion/CL-ING-AOU-016.md) — authors·paper_authors 정렬 배치 Upsert(데드락 방지·ORCID 병합·구 링크 정리) 헬퍼 (`ingestion/adapter-out`)
- [`CL-PPR-DOM-011`](CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
