---
id: CL-PPR-DOM-018
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/ReciprocalRankFusion.java
reqs: [FR-101, NFR-01]
pattern: DomainPolicy
---

# CL-PPR-DOM-018 — `ReciprocalRankFusion`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 어휘(FTS/trgm) 순위 목록과 `pgvector` 코사인 순위 목록을 순수 Java 21 `k=60` Reciprocal Rank Fusion 공식으로 융합·정렬한다.
- **비책임 (Does NOT Own):** SQL 조회, 임베딩 API 호출, 페이지 커서 생성.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `fuse(lexicalRanked, vectorRanked, limit)`: `score = Σ 1/(k + rank)` (1-indexed), 동점은 `citationCount DESC, paperId DESC`로 결정론적 정렬.
- `smoothingK >= 1`, `limit >= 1`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 프레임워크 무의존 순수 `DomainPolicy`로 분리해 DB·외부 LLM 없이 단위 테스트로 결정론을 증명한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-CFG-001`(`PaperDomainConfig`)이 빈으로 등록하고 `CL-PPR-APP-001`(`SearchPapersQueryHandler`)이 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `smoothingK` 기본값(`60`) 변경 시 `EXP-07` `Recall@10` / `MRR@10` 재측정이 필요하다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` 하이브리드 검색 RRF 융합기 최초 작성 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-018`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/ReciprocalRankFusion.java`](../../../../backend/src/main/java/com/citelens/paper/domain/ReciprocalRankFusion.java) (`72줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-APP-001`](CL-PPR-APP-001.md) — 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러 (`paper/application`)
- [`CL-PPR-CFG-001`](CL-PPR-CFG-001.md) — venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립 (`paper/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
