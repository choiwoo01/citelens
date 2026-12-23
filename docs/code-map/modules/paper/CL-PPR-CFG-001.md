---
id: CL-PPR-CFG-001
feature: paper
layer: config
file: backend/src/main/java/com/citelens/paper/config/PaperDomainConfig.java
reqs: [FR-101, FR-102]
pattern: BeanConfig
---

# CL-PPR-CFG-001 — `PaperDomainConfig`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/paper/config/PaperDomainConfig.java`
- **패턴 / 계층:** `BeanConfig` (`paper` / `config`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `BeanConfig` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-PPR-CFG-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-101, FR-102`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/config/PaperDomainConfig.java`](../../../../backend/src/main/java/com/citelens/paper/config/PaperDomainConfig.java) (`97줄`, `java`)
- **Bounded Context / Layer:** `paper` / `config`
- **요구사항:** `FR-101`, `FR-102`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-005`](CL-PPR-DOM-005.md) — 학회·저널 별칭 사전 기반 VenueTier, ICORE 랭크, 워크숍 판별 정책 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-006`](CL-PPR-DOM-006.md) — 라플라스 스무딩 기반 최근 피인용 가속도 계산기 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-017`](CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-018`](CL-PPR-DOM-018.md) — 순수 Java 21 k=60 Reciprocal Rank Fusion(RRF) 어휘·벡터 순위 융합기 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
