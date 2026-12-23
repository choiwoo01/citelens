---
id: CL-LNS-DOM-007
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/OaLicensePolicy.java
reqs: [FR-402, NFR-07]
pattern: DomainPolicy
---

# CL-LNS-DOM-007 — OaLicensePolicy

## 1. 책임과 비책임 경계
- **책임:** 명시적 Open Access 라이선스(`cc-by`, `cc0`, `public-domain`, `arxiv`, `pmc-open`, `mit`, `apache-2.0`) 화이트리스트 기반 본문 임시 파싱 허용 여부를 판정한다.
- **비책임:** 저작권 메타데이터 수집 및 PDF 다운로드는 소유하지 않는다.

## 2. 공개 계약 및 불변식
- `isFullTextAllowed(boolean isOpenAccess, String oaLicense)`: `isOpenAccess == false` 또는 알 수 없는 라이선스는 항상 `false`.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 Java 도메인 정책으로 분리해 저작권 컴플라이언스(`NFR-07`)를 단위 테스트로 강제한다.

## 4. 연관 컴포넌트 상호작용
- `RunFullTextLensHandler`가 본문 파서 호출 전에 검증한다.

## 5. 수정 시 에이전트 주의사항
- 비-OA 출판사 라이선스를 화이트리스트에 임의 추가하지 않는다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-007`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/OaLicensePolicy.java`](../../../../backend/src/main/java/com/citelens/lens/domain/OaLicensePolicy.java) (`33줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-402`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-LNS-CFG-001`](CL-LNS-CFG-001.md) — OA 라이선스 정책 및 원문 근거 검증기 도메인 스프링 빈 조립 (`lens/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
<!-- AUTO-INDEX:END -->
