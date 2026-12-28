---
id: CL-TRE-AIN-005
feature: dependencytree
layer: adapter-in
file: backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RetractionImpactResponseDto.java
reqs: [FR-304]
pattern: ResponseDtoRecord
---

# CL-TRE-AIN-005 — RetractionImpactResponseDto

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `RetractionImpactReport`를 `openapi.yaml` `RetractionImpactResponse` DTO로 명시적 변환한다.
- **비책임 (Does NOT Own):** 도메인 집계 및 라우팅.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `from(RetractionImpactReport)` 정적 매퍼.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 불변 record + 명시적 Mapper.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RetractionImpactController`가 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `openapi.yaml` `RetractionImpactResponse`와 1:1 유지.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)
- `2026-12-28`: CP1 감사 수정 (`F-08`) — `truncated` 필드 매핑 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AIN-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RetractionImpactResponseDto.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RetractionImpactResponseDto.java) (`66줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-in`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-012`](CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-006`](CL-TRE-AIN-006.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 조회 REST 컨트롤러 (`dependencytree/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
