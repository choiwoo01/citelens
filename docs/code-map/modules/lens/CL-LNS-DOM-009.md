---
id: CL-LNS-DOM-009
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/FullTextCandidate.java
reqs: [FR-402, NFR-07]
pattern: ValueObject
---

# CL-LNS-DOM-009 — FullTextCandidate

## 1. 책임과 비책임 경계
- **책임:** 본문 파싱·검증 대상 논문의 OA 라이선스·PDF URL·PMCID·동료심사 상태·분야 프로파일을 묶는 불변 record.
- **비책임:** SQL 조인 조회는 `JdbcPaperLensAdapter`에 위임한다.

## 2. 공개 계약 및 불변식
- `paperId` non-null, `title` non-blank.

## 3. 적용 OOP 패턴 및 선택 근거
- ValueObject `record`로 파라미터 수를 줄이고 전략 어댑터(`FullTextSourcePort`) 계약을 단순화한다.

## 4. 연관 컴포넌트 상호작용
- `LensPaperSourcePort.findFullTextCandidate`가 반환하고 `RunFullTextLensHandler`와 파서 어댑터들이 소비한다.

## 5. 수정 시 에이전트 주의사항
- `PMCID`는 `paper_external_ids`에서 조인해 채운다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/FullTextCandidate.java`](../../../../backend/src/main/java/com/citelens/lens/domain/FullTextCandidate.java) (`37줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-402`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-001`](CL-LNS-AOU-001.md) — paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-003`](CL-LNS-AOU-003.md) — OA PDF 인메모리 조회·GROBID TEI XML 파싱(XXE 방어·CircuitBreaker·Bulkhead) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-004`](CL-LNS-AOU-004.md) — Europe PMC OA JATS Full-Text XML 파싱(XXE 방어·CircuitBreaker) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-LNS-POU-002`](CL-LNS-POU-002.md) — 관점 추출용 논문 초록 및 본문 후보 메타 스냅샷 조회 포트 (`lens/port-out`)
- [`CL-LNS-POU-004`](CL-LNS-POU-004.md) — OA 본문 파서 전략 포트(Europe PMC JATS XML, GROBID TEI XML) (`lens/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
<!-- AUTO-INDEX:END -->
