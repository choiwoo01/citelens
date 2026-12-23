---
id: CL-SHR-AIN-003
feature: shared
layer: adapter-in
file: backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaResponse.java
reqs: [NFR-06]
pattern: ResponseDtoRecord
---

# CL-SHR-AIN-003 — `SystemMetaResponse`

## 1. 책임과 비책임 경계
- **책임:** `GET /api/v1/system/meta` 응답 JSON 구조를 표현하는 불변 `record`.
- **비책임:** API 키나 비밀번호 등 민감 설정 노출 금지.

## 2. 공개 계약 및 불변식
- 필드: `service`, `llmProvider`, `filterModel`, `lensModel`, `lensSchemaVersion`, `lensPromptVersion`, `filterPromptVersion`, `timestamp`.

## 3. 적용 OOP 패턴 및 선택 근거
- 파일당 최상위 `public` 타입 1개 원칙을 지키기 위해 컨트롤러에서 DTO `record`를 분리했다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-AIN-002`(`SystemMetaController`)가 반환하며 프론트엔드 `SystemMeta`(`CL-SHR-MDL-001`)와 1:1 매핑된다.

## 5. 수정 시 에이전트 주의사항
- 절대 시크릿 필드를 추가하지 않는다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-AIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaResponse.java`](../../../../backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaResponse.java) (`22줄`, `java`)
- **Bounded Context / Layer:** `shared` / `adapter-in`
- **요구사항:** `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-AIN-002`](CL-SHR-AIN-002.md) — 런타임 LLM·프롬프트 버전 메타 정보 조회 REST 컨트롤러 (`shared/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
