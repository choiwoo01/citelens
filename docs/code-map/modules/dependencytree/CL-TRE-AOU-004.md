---
id: CL-TRE-AOU-004
feature: dependencytree
layer: adapter-out
file: backend/src/main/java/com/citelens/dependencytree/adapter/out/cache/RedisRelatedWorksCacheAdapter.java
reqs: [FR-304, NFR-02, NFR-05]
pattern: RedisCacheAdapter
---

# CL-TRE-AOU-004 — RedisRelatedWorksCacheAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `citelens:related:v1:{seedPaperId}:{limit}` 키로 연관 논문 추천 결과를 30분 TTL Redis JSON 캐시에 저장·조회한다.
- **비책임 (Does NOT Own):** SQL 집계 및 캐시 무효화 정책.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- Redis 장애 시 경고 로그 후 `Optional.empty()`로 DB 조회에 우회한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `RedisDependencyTreeCacheAdapter`와 동일한 Graceful Degradation 패턴.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `GetRelatedWorksHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 락을 사용하지 않는 단순 캐시 어댑터이며, `RelatedWorksResult` 변경 시 키 버전을 올린다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`, `NFR-02`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AOU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/out/cache/RedisRelatedWorksCacheAdapter.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/out/cache/RedisRelatedWorksCacheAdapter.java) (`66줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-out`
- **요구사항:** `FR-304`, `NFR-02`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-011`](CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-POU-004`](CL-TRE-POU-004.md) — 연관 논문 추천 결과 Redis 캐시(30분 TTL) 포트 (`dependencytree/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
