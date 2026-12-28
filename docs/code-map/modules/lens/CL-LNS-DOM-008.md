---
id: CL-LNS-DOM-008
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/EvidenceVerifier.java
reqs: [FR-402, NFR-04]
pattern: DomainPolicy
---

# CL-LNS-DOM-008 — EvidenceVerifier

## 1. 책임과 비책임 경계
- **책임:** NFKC·합자(`ﬁ`/`ﬂ`/`ﬀ`/`ﬃ`/`ﬄ`)·줄바꿈 하이픈·인용 대괄호 정규화 후 유사도($\ge 0.90$)를 계산하고, 통과 시 **서버 원본 문장**으로 치환(`VERIFIED`), 실패 시 `OMITTED_UNVERIFIED`로 격리한다.
- **비책임:** LLM 재시도 호출 및 DB 저장은 핸들러에 위임한다.

## 2. 공개 계약 및 불변식
- `DEFAULT_THRESHOLD = 0.90`. 통과 증거의 `verbatimQuote`는 항상 LLM 응답이 아닌 `IndexedDocument.Sentence.text()` 원본이다.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 Java DomainPolicy(`ADR-005`)로 환각 차단율 100%를 결정론적 단위 테스트로 증명한다.

## 4. 연관 컴포넌트 상호작용
- `ExtractAbstractLensHandler`, `RunFullTextLensHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항
- 임계치(`0.90`)를 낮추려면 ADR-005 개정 및 골든 샘플 20편 재검수가 필요하다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`, `NFR-04`)
- `2026-12-28`: Stage 3 (`v2.2`) `oaSourceUrl` 오버로드 및 동일 섹션 전후 문장 부착 추가 (`NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-008`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/EvidenceVerifier.java`](../../../../backend/src/main/java/com/citelens/lens/domain/EvidenceVerifier.java) (`183줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-402`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `declared`)
- [`CL-LNS-DOM-002`](CL-LNS-DOM-002.md) — 관점 축 검증 결과(Verified | OmittedUnverified) sealed interface (`lens/domain`, `declared`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `declared`)
- [`CL-LNS-DOM-006`](CL-LNS-DOM-006.md) — 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델 (`lens/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-APP-002`](CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-LNS-CFG-001`](CL-LNS-CFG-001.md) — OA 라이선스 정책 및 원문 근거 검증기 도메인 스프링 빈 조립 (`lens/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
<!-- AUTO-INDEX:END -->
