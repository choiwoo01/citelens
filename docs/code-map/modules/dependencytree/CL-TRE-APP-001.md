---
id: CL-TRE-APP-001
feature: dependencytree
layer: application
file: backend/src/main/java/com/citelens/dependencytree/application/service/GetDependencyTreeHandler.java
reqs: [FR-301, FR-302, NFR-02]
pattern: UseCaseHandler
---

# CL-TRE-APP-001 — `GetDependencyTreeHandler`

## 1. 책임과 비책임 경계
- **책임:** 입력 범위 검증(`hops: 1..3`, `maxNodes: 5..50`), 캐시 확인, 후보 서브그래프 조회, `DependencyTreePruner` 실행, 캐시 저장 오케스트레이션.
- **비책임:** SQL 작성, HTTP DTO 변환.

## 2. 공개 계약 및 불변식
- 시드 논문 부재 시 `PAPER_NOT_FOUND(404)`. 캐시 적중 시 `meta.cacheHit == true`.

## 3. 적용 OOP 패턴 및 선택 근거
- 1 UseCase = 1 Handler (`execute` 공개 메서드 1개) + `@Transactional(readOnly = true)`.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-PIN-001` 구현체. `CL-TRE-POU-001`, `CL-TRE-POU-002`, `CL-TRE-DOM-005` 조합.

## 5. 수정 시 에이전트 주의사항
- 외부 API 호출을 이 경로에 절대 추가하지 않는다(`NFR-02`).

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) `MainPathAnalyzer` 주입 및 CTE 절삭 사유 전달 연결 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-APP-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/service/GetDependencyTreeHandler.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/service/GetDependencyTreeHandler.java) (`73줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `application`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-010`](CL-TRE-DOM-010.md) — 가지치기 DAG 대상 Search Path Count(SPC) 위상 DP 주경로(3~5편) 추출기 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-PIN-001`](CL-TRE-PIN-001.md) — 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트 (`dependencytree/port-in`, `code_import`)
- [`CL-TRE-POU-001`](CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`, `code_import`)
- [`CL-TRE-POU-002`](CL-TRE-POU-002.md) — 의존성 트리 서브그래프 Redis 캐시 아웃바운드 포트 (`dependencytree/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
