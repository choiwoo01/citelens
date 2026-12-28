---
id: CL-TRE-DOM-001
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/TreeEdgeRole.java
reqs: [FR-301, FR-302]
pattern: ValueEnum
---

# CL-TRE-DOM-001 — `TreeEdgeRole`

## 1. 책임과 비책임 경계
- **책임:** 의존성 트리 간선의 역할(`PRIMARY` 트리 골격, `CROSS_LINK` 보조 교차 간선)을 정의한다.
- **비책임:** 간선 분류 알고리즘(`CL-TRE-DOM-005` 담당).

## 2. 공개 계약 및 불변식
- `openapi.yaml` `TreeEdge.edgeRole`과 1:1 일치.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 Java 21 `enum`으로 문자열 오타 방지.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-DOM-004`, `CL-TRE-DOM-005`, `CL-TRE-AIN-001`이 사용한다.

## 5. 수정 시 에이전트 주의사항
- 프론트엔드 `treeTypes.ts` `TreeEdgeRole`과 항상 일치 유지.

## 6. 변경 이력
- `2026-12-23`: Stage B (`FR-301~302`) 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/TreeEdgeRole.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/TreeEdgeRole.java) (`16줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
<!-- AUTO-INDEX:END -->
