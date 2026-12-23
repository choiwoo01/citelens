---
id: CL-TRE-PIN-001
feature: dependencytree
layer: port-in
file: backend/src/main/java/com/citelens/dependencytree/application/port/in/GetDependencyTreeUseCase.java
reqs: [FR-301, FR-302, NFR-02]
pattern: UseCasePort
---

# CL-TRE-PIN-001 — `GetDependencyTreeUseCase`

## 1. 책임과 비책임 경계
- **책임:** 의존성 트리 조회 유스케이스 인바운드 포트 정의.
- **비책임:** 캐시/SQL/REST 구현 세부사항.

## 2. 공개 계약 및 불변식
- `execute(PaperId seedPaperId, int hops, int maxNodes)` -> `DependencyTreeGraph`.

## 3. 적용 OOP 패턴 및 선택 근거
- 1 UseCase = 1 Port / 1 Handler 원칙 준수.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-AIN-002`가 호출하고 `CL-TRE-APP-001`이 구현한다.

## 5. 수정 시 에이전트 주의사항
- 파라미터 범위 검증은 핸들러에서 RFC 7807 `400 INVALID_REQUEST`로 변환한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-PIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/port/in/GetDependencyTreeUseCase.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/port/in/GetDependencyTreeUseCase.java) (`19줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `port-in`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-002`](CL-TRE-AIN-002.md) — 선행 의존성 트리 DAG 및 오염 경고 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
