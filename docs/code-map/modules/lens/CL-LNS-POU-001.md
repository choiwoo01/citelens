---
id: CL-LNS-POU-001
feature: lens
layer: port-out
file: backend/src/main/java/com/citelens/lens/application/port/out/PaperLensRepositoryPort.java
reqs: [FR-401, FR-502]
pattern: OutboundPort
---

# CL-LNS-POU-001 — `PaperLensRepositoryPort`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 저자 관점 및 완료 작업 레코드 영속화 포트.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/lens/application/port/out/PaperLensRepositoryPort.java`
- **패턴 / 계층:** `OutboundPort` (`lens` / `port-out`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `OutboundPort` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-LNS-POU-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-401, FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-POU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/port/out/PaperLensRepositoryPort.java`](../../../../backend/src/main/java/com/citelens/lens/application/port/out/PaperLensRepositoryPort.java) (`38줄`, `java`)
- **Bounded Context / Layer:** `lens` / `port-out`
- **요구사항:** `FR-401`, `FR-402`, `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-PIN-002`](CL-LNS-PIN-002.md) — 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트 (`lens/port-in`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-001`](CL-LNS-AOU-001.md) — paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-001`](CL-LNS-APP-001.md) — 저장된 저자 관점 조회 유스케이스 핸들러 (`lens/application`)
- [`CL-LNS-APP-002`](CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
