# ADR-008: 프리프린트 Soft Classification · 다중 신호 동료심사 판정 · Partial Index

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** v1.1 (Stage A)
- **관련 요구사항:** `FR-101`, `FR-102`, `FR-202`, `FR-302`, `FR-401`, `NFR-01`, `NFR-04`

---

## 1. 배경 및 문제 상황 (Context)
- 비검증 프리프린트와 사후 철회 논문이 기본 검색 및 AI 저자 관점 분석(Lens)에 섞이면 서비스 신뢰도가 급락한다.
- 그러나 실제 학술 메타데이터에는 3가지 함정이 존재한다.
  1. `is_peer_reviewed` 단일 불리언이 없으며, OpenAlex의 `primary_location`이 매핑 지연으로 `arXiv`에 머물러 NeurIPS/ICML/ICLR 정식 논문이 프리프린트로 오판될 수 있다.
  2. OpenAlex `is_retracted` 플래그는 조사 중인 우려 표명(`Expression of concern`)까지 철회로 뭉뚱그리는 과분류 사례가 있다.
  3. 프리프린트를 DB에서 물리 삭제(Hard Delete)하면, 정식 논문 A → 테크 리포트/프리프린트 B → 정식 논문 C로 이어지는 **인용 의존성 트리 계보가 끊긴다**.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): Soft Classification + 다중 신호 판정기 + PostgreSQL Partial Index** — DB에는 `review_status`로 소프트 분류 저장하되, 검색·Dry-Run·AI Lens 기본값은 `PEER_REVIEWED` 이상으로 엄격 제한하고, 동료심사 전용 부분 인덱스로 성능과 인덱스 크기를 동시에 최적화한다.
2. **대안 B (기각): 프리프린트 물리 삭제(Hard Delete)** — 인용 그래프 연결성과 출판 후 승격 경로가 영구 손실된다.
3. **대안 C (기각): `primary_location` 및 `is_retracted` 단일 필드 신뢰** — 정식 AI 학회 논문 누락 및 EoC 논문 오차단이 발생한다.

## 3. 결정 사항 및 근거 (Decision)
- `PeerReviewStatusClassifier`(순수 Java 21)는 ① 노이즈 타입(`paratext`/`erratum`/`editorial`/`letter`) 원천 제외 → ② **Retraction Watch 세부 사유 우선 적용**(`Retraction` → `RETRACTED`, `Expression of concern` → `CONCERN_FLAGGED`, OpenAlex 이진 플래그 보정) → ③ **OpenAlex `locations[]` 전체 배열 전수 검사**(`publishedVersion`/`acceptedVersion`, `is_accepted`, `is_published`, `journal`/`conference`, `DBLP`, `DOAJ`, `CWTS Core`, `TOP_CONF`/`TOP_JOURNAL`) 순으로 `review_status`를 결정한다.
- PostgreSQL `V5` 마이그레이션에 동료심사 전용 부분 인덱스(`idx_papers_peer_reviewed_profile_fwci`, `idx_papers_peer_reviewed_tier_accel`, `idx_papers_peer_reviewed_fts`, `idx_papers_integrity_alerts`)를 추가하고 `EXP-01B`로 전체 인덱스 대비 크기(MB)·버퍼·지연을 정량 증명한다.
- `lens` 추출 핸들러는 `RETRACTED` 및 `PREPRINT`/`EXCLUDED_NOISE` 논문을 즉시 거부해 비검증 주장 유입을 차단한다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - AI/ML 정식 학회 논문 오탐 배제 및 EoC/확정 철회 구분 정확도 향상.
  - 인용 의존성 트리 단절 0건 + 조상 철회/우려 논문 오염 경고 가능.
  - 기본 검색 인덱스 크기 감소 및 `Shared Buffers` 캐시 효율 상승(`EXP-01B` 실측).
- **감수하는 한계/비용 (Cons & Risks):**
  - 프리프린트 행도 `papers` 테이블 저장 공간을 계속 차지한다.
  - 부분 인덱스 조건이 늘어나면 쓰기 경로의 인덱스 유지 비용이 소폭 증가한다.

## 5. 향후 전환 트리거 (Evolution Threshold)
- 전체 논문 중 프리프린트·노이즈 비중이 **70%를 초과**해 `papers` 테이블 `VACUUM` 부하 또는 배치 쓰기 지연이 임계치를 넘길 경우, `review_status` 기준 선언적 테이블 파티셔닝을 검토한다.
