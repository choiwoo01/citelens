---
id: CL-TRE-DOM-003
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/CandidateNode.java
reqs: [FR-301, FR-302]
pattern: ValueObject
---

# CL-TRE-DOM-003 — `CandidateNode`

## 1. 책임과 비책임 경계
- **책임:** 재귀 CTE 후보 논문의 메타·신뢰성(`reviewStatus`, `documentType`, `fwci`) 스냅샷을 담는다.
- **비책임:** JSON 직렬화 및 SQL 조회.

## 2. 공개 계약 및 불변식
- `publishedDate`는 `null` 허용(전순서 정렬 시 최후순).

## 3. 적용 OOP 패턴 및 선택 근거
- 불변 `record`로 다중 스레드 안전 및 단위 테스트 단순화.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-AOU-001`이 생성하고 `CL-TRE-DOM-005`가 전순서·오염 집계에 사용한다.

## 5. 수정 시 에이전트 주의사항
- `reviewStatus` 누락 없이 전달해야 조상 철회/우려 카운트가 정확하다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/CandidateNode.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/CandidateNode.java) (`31줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](../paper/CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`)
- [`CL-TRE-POU-001`](CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
<!-- AUTO-INDEX:END -->
