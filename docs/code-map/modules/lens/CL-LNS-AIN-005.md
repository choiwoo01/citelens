---
id: CL-LNS-AIN-005
feature: lens
layer: adapter-in
file: backend/src/main/java/com/citelens/lens/adapter/in/web/DiffLensController.java
reqs: [FR-403]
pattern: RestController
---

# CL-LNS-AIN-005 — `POST /api/v1/lenses/compare` Diff Lens REST 컨트롤러

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/lenses/compare` Diff Lens REST 컨트롤러
- **비책임 (Does NOT Own):** 도메인 규칙·트랜잭션 관리

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `POST /api/v1/lenses/compare`
- **불변식 (Invariants):** 얇은 위임 컨트롤러(`@Transactional` 금지).
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** RestController
- **선택 이유:** UseCase 인바운드 포트만 의존한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-403)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AIN-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/in/web/DiffLensController.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/in/web/DiffLensController.java) (`41줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-in`
- **요구사항:** `FR-403`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-AIN-004`](CL-LNS-AIN-004.md) — Diff Lens 비교 매트릭스·종합 응답 OpenAPI 1:1 매핑 DTO 및 명시적 Mapper (`lens/adapter-in`, `declared`)
- [`CL-LNS-PIN-004`](CL-LNS-PIN-004.md) — 다중 논문 5축 비교 매트릭스 및 종합(합의/상충/연구 공백) 유스케이스 인바운드 포트 (`lens/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-LNS-API-002`](CL-LNS-API-002.md) — 공유 엔드포인트 `POST /api/v1/lenses/compare` (`lens/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
