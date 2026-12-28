---
id: CL-LNS-AIN-006
feature: lens
layer: adapter-in
file: backend/src/main/java/com/citelens/lens/adapter/in/web/AuthorTrajectoryResponseDto.java
reqs: [FR-404]
pattern: ResponseDto
---

# CL-LNS-AIN-006 — 논문 저자 목록 및 저자 관점 진화 궤적 OpenAPI 1:1 매핑 응답 DTO

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 논문 저자 목록 및 저자 관점 진화 궤적 OpenAPI 1:1 매핑 응답 DTO
- **비책임 (Does NOT Own):** 도메인 검증 및 비즈니스 로직

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `fromAuthors`, `fromTrajectory`
- **불변식 (Invariants):** `openapi.yaml` `PaperAuthorsResponse`, `AuthorTrajectoryResponse`와 1:1 일치.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ResponseDto + ExplicitMapper
- **선택 이유:** API 응답 형태 변경의 폭발 반경을 단일 DTO로 격리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-404)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AIN-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/in/web/AuthorTrajectoryResponseDto.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/in/web/AuthorTrajectoryResponseDto.java) (`84줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-in`
- **요구사항:** `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-011`](CL-LNS-DOM-011.md) — 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 불변 도메인 모델 및 지문 계산기 (`lens/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AIN-007`](CL-LNS-AIN-007.md) — 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회·생성 REST 컨트롤러 (`lens/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
