---
id: CL-TRE-CFG-001
feature: dependencytree
layer: config
file: backend/src/main/java/com/citelens/dependencytree/config/DependencyTreeConfig.java
reqs: [FR-301, FR-302]
pattern: BeanConfig
---

# CL-TRE-CFG-001 — `DependencyTreeConfig`

## 1. 책임과 비책임 경계
- **책임:** 순수 Java `DependencyTreePruner`를 Spring 빈으로 등록한다.
- **비책임:** 비즈니스 규칙 구현.

## 2. 공개 계약 및 불변식
- `@Bean DependencyTreePruner`.

## 3. 적용 OOP 패턴 및 선택 근거
- `domain/` 계층에 `@Component`를 오염시키지 않기 위해 `config/`에서 조립한다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-DOM-005`를 생성해 `CL-TRE-APP-001`에 주입한다.

## 5. 수정 시 에이전트 주의사항
- 도메인 가중치 파라미터 외부화 시 불변 설정 record 주입으로 확장한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) `MainPathAnalyzer` 도메인 빈 등록 추가 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/config/DependencyTreeConfig.java`](../../../../backend/src/main/java/com/citelens/dependencytree/config/DependencyTreeConfig.java) (`30줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `config`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-010`](CL-TRE-DOM-010.md) — 가지치기 DAG 대상 Search Path Count(SPC) 위상 DP 주경로(3~5편) 추출기 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
