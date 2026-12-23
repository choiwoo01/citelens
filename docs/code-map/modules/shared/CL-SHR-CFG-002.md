---
id: CL-SHR-CFG-002
feature: shared
layer: config
file: backend/src/main/java/com/citelens/shared/config/ClockConfig.java
reqs: [INFRA]
pattern: BeanConfig
---

# CL-SHR-CFG-002 — `ClockConfig`

## 1. 책임과 비책임 경계
- **책임:** 시간 의존 컴포넌트가 `Instant.now()` 대신 주입받아 쓸 UTC `Clock` 빈을 제공한다.
- **비책임:** 타임존 변환 및 날짜 포맷팅 로직.

## 2. 공개 계약 및 불변식
- `Clock.systemUTC()` 단일 빈 반환.

## 3. 적용 OOP 패턴 및 선택 근거
- 시간 의존성을 생성자 주입으로 격리해 단위 테스트에서 `Clock.fixed(...)`로 결정론적 검증을 보장한다.

## 4. 연관 컴포넌트 상호작용
- `SystemMetaController`, `analysisjob` Lease 계산 등 시간 의존 클래스가 주입받는다.

## 5. 수정 시 에이전트 주의사항
- DB/타임스탬프 정합성을 위해 UTC 기준을 유지한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CFG-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/config/ClockConfig.java`](../../../../backend/src/main/java/com/citelens/shared/config/ClockConfig.java) (`23줄`, `java`)
- **Bounded Context / Layer:** `shared` / `config`
- **요구사항:** `INFRA`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
