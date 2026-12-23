---
id: CL-LNS-POU-004
feature: lens
layer: port-out
file: backend/src/main/java/com/citelens/lens/application/port/out/FullTextSourcePort.java
reqs: [FR-402, NFR-07]
pattern: StrategyPort
---

# CL-LNS-POU-004 — FullTextSourcePort

## 1. 책임과 비책임 경계
- **책임:** OA 본문 파서 전략(Europe PMC JATS XML, GROBID TEI XML)의 공통 추상화 인터페이스.
- **비책임:** 원문 바이트 영속 저장 금지(`NFR-07`).

## 2. 공개 계약 및 불변식
- `supports(FullTextCandidate)`, `fetchIndexedFullText(FullTextCandidate)`는 실패 시 예외 대신 `Optional.empty()`를 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거
- Strategy Pattern(`@Order`)으로 의학 JATS XML 우선 → 일반 OA PDF GROBID 순으로 확장 가능하게 구성한다.

## 4. 연관 컴포넌트 상호작용
- `EuropePmcFullTextAdapter`(`Order(1)`), `GrobidFullTextAdapter`(`Order(2)`)가 구현한다.

## 5. 수정 시 에이전트 주의사항
- 신규 파서(예: Nougat/Marker) 추가 시 구현체 빈만 등록하면 코어 핸들러 수정이 불필요하다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-POU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/port/out/FullTextSourcePort.java`](../../../../backend/src/main/java/com/citelens/lens/application/port/out/FullTextSourcePort.java) (`23줄`, `java`)
- **Bounded Context / Layer:** `lens` / `port-out`
- **요구사항:** `FR-402`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-006`](CL-LNS-DOM-006.md) — 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-009`](CL-LNS-DOM-009.md) — 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함) (`lens/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-003`](CL-LNS-AOU-003.md) — OA PDF 인메모리 조회·GROBID TEI XML 파싱(XXE 방어·CircuitBreaker·Bulkhead) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-004`](CL-LNS-AOU-004.md) — Europe PMC OA JATS Full-Text XML 파싱(XXE 방어·CircuitBreaker) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
