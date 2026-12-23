---
id: CL-SHR-CFG-001
feature: shared
layer: config
file: backend/src/main/java/com/citelens/shared/config/CiteLensApplication.java
reqs: [INFRA]
pattern: BootstrapConfig
---

# CL-SHR-CFG-001 — `CiteLensApplication`

## 1. 책임과 비책임 경계
- **책임:** `com.citelens` 전역 컴포넌트·`@ConfigurationProperties` 스캔을 포함한 Spring Boot 3.3+ 기동 진입점.
- **비책임:** 개별 도메인 빈 설정 및 비즈니스 로직.

## 2. 공개 계약 및 불변식
- `scanBasePackages = "com.citelens"`로 7개 Bounded Context를 모두 인식한다.

## 3. 적용 OOP 패턴 및 선택 근거
- 애플리케이션 부트스트랩을 별도 `config` 클래스에 분리해 Feature 패키지 대칭성을 유지한다.

## 4. 연관 컴포넌트 상호작용
- 전체 Spring Context 조립 루트.

## 5. 수정 시 에이전트 주의사항
- `scanBasePackages` 변경 시 모든 Feature 빈 등록과 `Testcontainers` 통합 테스트가 영향을 받는다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/config/CiteLensApplication.java`](../../../../backend/src/main/java/com/citelens/shared/config/CiteLensApplication.java) (`23줄`, `java`)
- **Bounded Context / Layer:** `shared` / `config`
- **요구사항:** `INFRA`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/support/AbstractIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/support/AbstractIntegrationTest.java)
<!-- AUTO-INDEX:END -->
