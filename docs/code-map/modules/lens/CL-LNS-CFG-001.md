---
id: CL-LNS-CFG-001
feature: lens
layer: config
file: backend/src/main/java/com/citelens/lens/config/LensDomainConfig.java
reqs: [FR-402, NFR-04, NFR-07]
pattern: BeanConfig
---

# CL-LNS-CFG-001 — LensDomainConfig

## 1. 책임과 비책임 경계
- **책임:** 순수 Java 도메인 정책(`OaLicensePolicy`, `EvidenceVerifier`)을 스프링 빈으로 등록한다.
- **비책임:** 도메인 규칙 구현 및 외부 어댑터 로직.

## 2. 공개 계약 및 불변식
- 상태 없는 싱글톤 빈 2종 등록.

## 3. 적용 OOP 패턴 및 선택 근거
- `domain/` 패키지의 프레임워크 오염을 차단한다.

## 4. 연관 컴포넌트 상호작용
- `ExtractAbstractLensHandler`, `RunFullTextLensHandler`에 주입된다.

## 5. 수정 시 에이전트 주의사항
- 도메인 클래스에 `@Component`를 붙이지 않는다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/config/LensDomainConfig.java`](../../../../backend/src/main/java/com/citelens/lens/config/LensDomainConfig.java) (`29줄`, `java`)
- **Bounded Context / Layer:** `lens` / `config`
- **요구사항:** `FR-402`, `NFR-04`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-007`](CL-LNS-DOM-007.md) — Open Access 라이선스 화이트리스트 기반 본문 임시 파싱 허용 정책 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-008`](CL-LNS-DOM-008.md) — NFKC·합자·하이픈·인용괄호 정규화 기반 문장 ID 원문 근거 검증기(>=0.90 치환) (`lens/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
