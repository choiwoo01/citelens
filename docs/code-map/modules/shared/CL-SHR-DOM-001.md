---
id: CL-SHR-DOM-001
feature: shared
layer: domain
file: backend/src/main/java/com/citelens/shared/domain/PaperId.java
reqs: [SHARED]
pattern: ValueObject
---

# CL-SHR-DOM-001 — `PaperId`

## 1. 책임과 비책임 경계
- **책임:** 정규화 논문 PK(`long`)가 항상 양수(`> 0`)임을 컴팩트 생성자에서 강제한다.
- **비책임:** DOI/arXiv 등 외부 식별자 정규화(`paper`/`ingestion` 담당).

## 2. 공개 계약 및 불변식
- `public record PaperId(long value)` — `value <= 0` 시 `IllegalArgumentException` 발생.

## 3. 적용 OOP 패턴 및 선택 근거
- Java 21 불변 `record` Value Object로 원시 `long` 파라미터 오용(예: `citing` vs `cited` 순서 실수)을 줄인다.

## 4. 연관 컴포넌트 상호작용
- `paper`, `dependencytree`, `lens`, `analysisjob` 도메인 전반에서 공유된다.

## 5. 수정 시 에이전트 주의사항
- `domain` 순수 Java 원칙 준수(외부 프레임워크 import 금지).

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-DOM-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/domain/PaperId.java`](../../../../backend/src/main/java/com/citelens/shared/domain/PaperId.java) (`19줄`, `java`)
- **Bounded Context / Layer:** `shared` / `domain`
- **요구사항:** `SHARED`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
