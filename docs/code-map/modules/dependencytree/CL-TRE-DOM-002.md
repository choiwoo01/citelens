---
id: CL-TRE-DOM-002
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/CandidateEdge.java
reqs: [FR-301]
pattern: ValueObject
---

# CL-TRE-DOM-002 — `CandidateEdge`

## 1. 책임과 비책임 경계
- **책임:** DB 재귀 CTE가 1차 추출한 후보 인용 간선 불변 데이터를 보관한다.
- **비책임:** 시드 맥락 재가중치 계산.

## 2. 공개 계약 및 불변식
- `record(citingPaperId, citedPaperId, depth, isInfluential, intentType, baseEdgeScore)`.

## 3. 적용 OOP 패턴 및 선택 근거
- 불변 `record`로 도메인 가지치기 파이프라인의 순수성을 보장한다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-AOU-001`이 생성하고 `CL-TRE-DOM-005`가 소비한다.

## 5. 수정 시 에이전트 주의사항
- DB 컬럼명 변경 시 `JdbcCitationSubgraphAdapter` 매핑을 함께 갱신한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) `citationStance` 및 `citationContexts` 필드 확장 (`FR-303`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/CandidateEdge.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/CandidateEdge.java) (`41줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-007`](CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`)
- [`CL-TRE-POU-001`](CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
<!-- AUTO-INDEX:END -->
