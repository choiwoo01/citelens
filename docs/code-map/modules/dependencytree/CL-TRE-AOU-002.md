---
id: CL-TRE-AOU-002
feature: dependencytree
layer: adapter-out
file: backend/src/main/java/com/citelens/dependencytree/adapter/out/cache/RedisDependencyTreeCacheAdapter.java
reqs: [FR-301, NFR-02, NFR-05]
pattern: RedisCacheAdapter
---

# CL-TRE-AOU-002 — `RedisDependencyTreeCacheAdapter`

## 1. 책임과 비책임 경계
- **책임:** `DependencyTreeGraph` JSON을 Redis 키 `citelens:tree:v3:{seed}:{dir}:{hops}:{maxNodes}`(TTL 10분)로 캐시한다.
- **비책임:** Redis 장애 시 호출 실패 전파(Bypass 로그 후 정상 PostgreSQL 조회).

## 2. 공개 계약 및 불변식
- 캐시 적중 시 `DependencyTreeGraph` 반환, 실패 시 `Optional.empty()`.

## 3. 적용 OOP 패턴 및 선택 근거
- 캐시 장애 격리(`NFR-05`)를 어댑터 경계에서 완결한다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-POU-002` 구현체.

## 5. 수정 시 에이전트 주의사항
- `ObjectMapper`가 `record`와 `BigDecimal`/Enum을 무손실 직렬화하도록 `DependencyTreeGraph` 필드 호환성을 유지한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) 스키마 확장에 따른 Redis 캐시 키 네임스페이스 `citelens:tree:v2:` → `citelens:tree:v3:` 상향 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AOU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/out/cache/RedisDependencyTreeCacheAdapter.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/out/cache/RedisDependencyTreeCacheAdapter.java) (`65줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-out`
- **요구사항:** `FR-301`, `NFR-02`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-POU-002`](CL-TRE-POU-002.md) — 의존성 트리 서브그래프 Redis 캐시 아웃바운드 포트 (`dependencytree/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
