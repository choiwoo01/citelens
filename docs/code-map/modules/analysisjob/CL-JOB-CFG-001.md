---
id: CL-JOB-CFG-001
feature: analysisjob
layer: config
file: backend/src/main/java/com/citelens/analysisjob/config/AnalysisJobConfig.java
reqs: [FR-502]
pattern: BeanConfig
---

# CL-JOB-CFG-001 — AnalysisJobConfig

## 1. 책임과 비책임 경계
- **책임:** Outbox 폴링 스케줄링(`@EnableScheduling`) 활성화.
- **비책임:** 비즈니스 로직.

## 2. 공개 계약 및 불변식
- 없음.

## 3. 적용 OOP 패턴 및 선택 근거
- BeanConfig (Composition Root).

## 4. 연관 컴포넌트 상호작용
- `OutboxPollingScheduler` 구동.

## 5. 수정 시 에이전트 주의사항
- 없음.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/config/AnalysisJobConfig.java`](../../../../backend/src/main/java/com/citelens/analysisjob/config/AnalysisJobConfig.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `config`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
