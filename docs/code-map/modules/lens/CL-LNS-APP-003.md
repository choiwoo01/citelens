---
id: CL-LNS-APP-003
feature: lens
layer: application
file: backend/src/main/java/com/citelens/lens/application/service/RunFullTextLensHandler.java
reqs: [FR-401, FR-402, NFR-04, NFR-05, NFR-07]
pattern: UseCaseHandler
---

# CL-LNS-APP-003 — RunFullTextLensHandler

## 1. 책임과 비책임 경계
- **책임:** 동료심사 가드 → OA 라이선스 확인 → JATS/GROBID 전략 파싱(실패 시 초록 강등) → Gemini 5축 추출 → `EvidenceVerifier` 검증 및 미통과 축 최대 1회 재시도 → 저장.
- **비책임:** Outbox·Lease·DLQ 관리 및 `@Transactional`로 외부 I/O 감싸기.

## 2. 공개 계약 및 불변식
- 단일 공개 메서드 `run(Command)`. 외부 I/O 구간은 트랜잭션 밖에서 실행된다. 미통과 축은 재시도 실패 시 `OMITTED_UNVERIFIED`로 격리된다.

## 3. 적용 OOP 패턴 및 선택 근거
- `1-UseCase-1-Handler` + `Strategy` 주입으로 신규 파서 추가와 장애 강등을 격리한다.

## 4. 연관 컴포넌트 상호작용
- `FullTextSourcePort`, `OaLicensePolicy`, `EvidenceVerifier`, `LensLlmPort`, `PaperLensRepositoryPort`를 조율한다.

## 5. 수정 시 에이전트 주의사항
- `retryOnceSafely`는 축당 1회를 초과하지 않아야 한다(비용 상한 `NFR-03`).

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-401`, `FR-402`)
- `2026-12-28`: Stage 3 (`v2.2`) `Evidence Jump`용 OA 원문 링크(`oaPdfUrl` / PMC URL) 전달 추가 (`NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-APP-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/service/RunFullTextLensHandler.java`](../../../../backend/src/main/java/com/citelens/lens/application/service/RunFullTextLensHandler.java) (`168줄`, `java`)
- **Bounded Context / Layer:** `lens` / `application`
- **요구사항:** `FR-401`, `FR-402`, `NFR-04`, `NFR-05`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-002`](CL-LNS-DOM-002.md) — 관점 축 검증 결과(Verified | OmittedUnverified) sealed interface (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-006`](CL-LNS-DOM-006.md) — 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-007`](CL-LNS-DOM-007.md) — Open Access 라이선스 화이트리스트 기반 본문 임시 파싱 허용 정책 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-008`](CL-LNS-DOM-008.md) — NFKC·합자·하이픈·인용괄호 정규화 기반 문장 ID 원문 근거 검증기(>=0.90 치환) (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-009`](CL-LNS-DOM-009.md) — 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함) (`lens/domain`, `code_import`)
- [`CL-LNS-PIN-003`](CL-LNS-PIN-003.md) — 본문 파싱·원문 근거 검증(>=0.90)·1회 축 재시도 기반 저자 관점 실행 포트 (`lens/port-in`, `code_import`)
- [`CL-LNS-POU-001`](CL-LNS-POU-001.md) — 저자 관점 및 완료 작업 레코드 영속화 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-002`](CL-LNS-POU-002.md) — 관점 추출용 논문 초록 및 본문 후보 메타 스냅샷 조회 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-003`](CL-LNS-POU-003.md) — 외부 LLM(Gemini) 5축 저자 관점 추출 및 단일 축 재시도 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-004`](CL-LNS-POU-004.md) — OA 본문 파서 전략 포트(Europe PMC JATS XML, GROBID TEI XML) (`lens/port-out`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
<!-- AUTO-INDEX:END -->
