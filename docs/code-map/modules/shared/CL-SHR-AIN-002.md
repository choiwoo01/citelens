---
id: CL-SHR-AIN-002
feature: shared
layer: adapter-in
file: backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaController.java
reqs: [NFR-06]
pattern: RestController
---

# CL-SHR-AIN-002 — `SystemMetaController`

## 1. 책임과 비책임 경계
- **책임:** `GET /api/v1/system/meta`로 현재 활성화된 LLM 공급자·모델명·프롬프트/스키마 버전·서버 시각을 반환한다.
- **비책임:** DB/Redis 상태 변경 및 비즈니스 유스케이스 실행.

## 2. 공개 계약 및 불변식
- `GET /api/v1/system/meta` → `200 OK` (`SystemMetaResponse`). 민감 키는 절대 포함하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거
- `CiteLensRuntimeProperties`와 `Clock`을 생성자 주입받아 단위 테스트가 단순하고 결정론적이다.

## 4. 연관 컴포넌트 상호작용
- 프론트엔드 `CL-SHR-API-001`(`httpClient.ts`)과 `GET /api/v1/system/meta` 크로스스택 자동 링크로 연결된다.

## 5. 수정 시 에이전트 주의사항
- `@Transactional` 금지. 응답 스키마 변경 시 프론트엔드 `CL-SHR-MDL-001`을 함께 수정한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-AIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaController.java`](../../../../backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaController.java) (`44줄`, `java`)
- **Bounded Context / Layer:** `shared` / `adapter-in`
- **요구사항:** `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-AIN-003`](CL-SHR-AIN-003.md) — 시스템 메타 정보 REST 응답 불변 record (`shared/adapter-in`, `declared`)
- [`CL-SHR-CFG-003`](CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-SHR-API-001`](CL-SHR-API-001.md) — 공유 엔드포인트 `GET /api/v1/system/meta` (`shared/api`)

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
