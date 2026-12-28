---
id: CL-LNS-DOM-006
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/IndexedDocument.java
reqs: [FR-402, NFR-04]
pattern: ValueObject
---

# CL-LNS-DOM-006 — IndexedDocument

## 1. 책임과 비책임 경계
- **책임:** `sec{N}_s{M}` 문장 ID로 앵커링된 원문 섹션/문장 목록과 빠른 ID Lookup, 초록 분할 팩토리(`fromAbstract`), 프롬프트 직렬화를 제공한다.
- **비책임:** XML 파싱 및 PDF 다운로드는 소유하지 않는다.

## 2. 공개 계약 및 불변식
- `Sentence.sentenceId`: `^sec[0-9]+_s[0-9]+$` 정규식 강제. `sourceMode`: `FULL_TEXT_VERIFIED | ABSTRACT_ONLY`.

## 3. 적용 OOP 패턴 및 선택 근거
- 불변 `record`로 서버 원본 문장을 안전하게 격리해 `EvidenceVerifier` 원문 치환 기준을 보장한다.

## 4. 연관 컴포넌트 상호작용
- `GrobidFullTextAdapter`, `EuropePmcFullTextAdapter`가 생성하고 `GeminiLensAdapter`, `EvidenceVerifier`가 소비한다.

## 5. 수정 시 에이전트 주의사항
- `MAX_PROMPT_CHARS`(18,000) 조정 시 토큰 예산(`NFR-03`)을 재계산한다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`)
- `2026-12-28`: Stage 3 (`v2.2`) 동일 섹션 전후 문맥 조회(`SentenceNeighbors`, `findNeighbors`) 추가 (`NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/IndexedDocument.java`](../../../../backend/src/main/java/com/citelens/lens/domain/IndexedDocument.java) (`143줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-402`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-002`](CL-LNS-AOU-002.md) — Gemini generateContent(x-goog-api-key, responseJsonSchema, 단일 축 재시도) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-003`](CL-LNS-AOU-003.md) — OA PDF 인메모리 조회·GROBID TEI XML 파싱(XXE 방어·CircuitBreaker·Bulkhead) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-004`](CL-LNS-AOU-004.md) — Europe PMC OA JATS Full-Text XML 파싱(XXE 방어·CircuitBreaker) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-002`](CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-LNS-DOM-008`](CL-LNS-DOM-008.md) — NFKC·합자·하이픈·인용괄호 정규화 기반 문장 ID 원문 근거 검증기(>=0.90 치환) (`lens/domain`)
- [`CL-LNS-POU-003`](CL-LNS-POU-003.md) — 외부 LLM(Gemini) 5축 저자 관점 추출 및 단일 축 재시도 포트 (`lens/port-out`)
- [`CL-LNS-POU-004`](CL-LNS-POU-004.md) — OA 본문 파서 전략 포트(Europe PMC JATS XML, GROBID TEI XML) (`lens/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
<!-- AUTO-INDEX:END -->
