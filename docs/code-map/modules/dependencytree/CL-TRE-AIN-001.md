---
id: CL-TRE-AIN-001
feature: dependencytree
layer: adapter-in
file: backend/src/main/java/com/citelens/dependencytree/adapter/in/web/DependencyTreeResponseDto.java
reqs: [FR-301, FR-302]
pattern: ResponseDtoRecord
---

# CL-TRE-AIN-001 — `DependencyTreeResponseDto`

## 1. 책임과 비책임 경계
- **책임:** `DependencyTreeGraph`를 OpenAPI `DependencyTreeResponse` 스키마와 1:1 일치하는 응답 DTO로 명시적 변환한다.
- **비책임:** 도메인 계산 및 비즈니스 규칙.

## 2. 공개 계약 및 불변식
- `TreeMetaDto`에 `retractedAncestorCount`, `concernAncestorCount`, `preprintAncestorCount`, `cycleRemovedCount`, `cacheHit` 포함.

## 3. 적용 OOP 패턴 및 선택 근거
- 정적 `from()` 매퍼로 리플렉션 복사 없이 타입 안전 변환.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-AIN-002`가 반환한다.

## 5. 수정 시 에이전트 주의사항
- `docs/api/openapi.yaml` `DependencyTreeResponse` 및 프론트엔드 `CL-TRE-MDL-001`과 동기화.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) `TreeMeta.{truncationReasons,mainPathPaperIds}` 및 `TreeEdge.{citationStance,citationContexts}` 응답 필드 추가 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/in/web/DependencyTreeResponseDto.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/in/web/DependencyTreeResponseDto.java) (`93줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-in`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-002`](CL-TRE-AIN-002.md) — 선행 의존성 트리 DAG 및 오염 경고 조회 REST 컨트롤러 (`dependencytree/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
