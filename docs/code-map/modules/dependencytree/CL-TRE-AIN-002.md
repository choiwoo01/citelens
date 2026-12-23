---
id: CL-TRE-AIN-002
feature: dependencytree
layer: adapter-in
file: backend/src/main/java/com/citelens/dependencytree/adapter/in/web/DependencyTreeController.java
reqs: [FR-301, FR-302, NFR-02]
pattern: RestController
---

# CL-TRE-AIN-002 — `DependencyTreeController`

## 1. 책임과 비책임 경계
- **책임:** `GET /api/v1/papers/{paperId}/dependency-tree` 요청 파라미터 바인딩 및 `GetDependencyTreeUseCase` 위임.
- **비책임:** 트랜잭션 관리, SQL 조회, 캐싱.

## 2. 공개 계약 및 불변식
- `hops`(기본 `3`), `maxNodes`(기본 `30`), `200 OK` / `400` / `404`.

## 3. 적용 OOP 패턴 및 선택 근거
- 얇은 어댑터로 도메인/애플리케이션 경계 침범 차단.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-PIN-001`, `CL-TRE-AIN-001` 사용.

## 5. 수정 시 에이전트 주의사항
- `@Transactional` 부착 금지.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/in/web/DependencyTreeController.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/in/web/DependencyTreeController.java) (`43줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-in`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-AIN-001`](CL-TRE-AIN-001.md) — DependencyTreeResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper (`dependencytree/adapter-in`, `declared`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-PIN-001`](CL-TRE-PIN-001.md) — 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트 (`dependencytree/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-TRE-API-001`](CL-TRE-API-001.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/dependency-tree` (`dependencytree/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
