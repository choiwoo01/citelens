---
trigger: always_on
description: CiteLens 주기적 적대적(전면 불신) 차분 감사 및 마일스톤 9대 Zero-Trust Stage-Gate 감사 규칙
---

# CiteLens Periodic Adversarial & Zero-Trust Stage-Gate Audit Rules

변동이 있는 모든 코드·SQL·설정·계약·테스트·문서는 **"신뢰할 수 없고 오류가 숨어 있다(Assume-Broken)"**는 가정으로 검토·감사한다. 이전 단계의 "통과" 보고, 캐시된 빌드 결과, 목(Mock) 단위 테스트, 문서상 주장을 절대 그대로 신뢰하지 않고, **독립 실행 증거**로 오류가 없음을 증명한다.

## 1. 전면 불신 원칙 (Assume-Broken / Guilty-Until-Proven-Innocent)
- 모든 변경 파일과 diff hunk는 결함이 존재한다고 가정하고 공격 시나리오를 세운 뒤 반증한다(`"문제없어 보인다"`, `"기존과 유사하다"` 서술 금지).
- 감사 시 직전 감사 커밋(`docs/audits/AUDIT_LEDGER.json`의 `last_audited_commit`) 이후 변동된 파일을 **100% 대상**에 올린다(`audit_tracker.py scope`, 샘플링 금지).
- 결함(`F-01`, `F-02`, ...)이 1건이라도 발견되면 수정 후 영향 범위를 재감사해 **미해결 결함 0건**을 증명하기 전까지 감사를 종료하지 않는다.

## 2. 주기적 감사 3계층 트리거 (Periodic Audit Cadence)
- **Tier 1 (매 변경·커밋):** 변경된 SQL·트랜잭션·분산 락/상태·계약·`catch`/폴백에 대해 즉시 반증 및 실실행 테스트를 수행한다.
- **Tier 2 (주기적 적대적 차분 감사 — 자동 추적 `docs/audits/AUDIT_LEDGER.json`):** 직전 감사 커밋 이후 아래 임계점 중 하나라도 도달하면 다음 기능 개발로 넘어가기 전에 반드시 [`.agents/skills/adversarial-audit/SKILL.md`](../skills/adversarial-audit/SKILL.md) 절차로 감사를 수행하고 `docs/audits/` 리포트 + 원장을 갱신한다.
  - 프로덕션 코드 변경 커밋 **`>= 3`개** 누적
  - 변경된 프로덕션 파일 **`>= 6`개** 누적
  - 프로덕션 코드 변경량(추가+삭제) **`>= 250`줄** 누적
  - **고위험 경로(High-Risk Surface) `>= 1`개** 변경 (SQL 마이그레이션/`.conf`, `*Lock*`/`*Cache*`/`*Outbox*`/`*Budget*`/`*RateLimit*`/`*Transaction*`/`*Security*`/`*Auth*`/`*DryRun*`/`*Lease*`/`*Retry*`/`*Dlq*`, `openapi.yaml`, `application*.yml`, `docker-compose*.yml`, `.agents/rules/*.md`, 거버넌스 스크립트, `.githooks/*`, `.github/workflows/*`)
- **Tier 3 (마일스톤 / 단계 전환 전면 감사):** `Phase 0 → v1.0 → v1.1 → v1.2 → v2.0 → v2.1 → ... → v3.0` 전환 직전에 아래 필수 9대 Zero-Trust 감사 + `audit_tracker.py check --validate-ledger --strict-due` 통과를 완료한다.

## 3. 변동 전수 7대 적대적 공격 축 (Adversarial Attack Axes)
1. **DB · 트랜잭션 · SQL:** `25P02` 중단 후 후속 SQL, `SET LOCAL` autocommit 소멸, 락/데드락, Flyway 비-트랜잭션, 인덱스/`EXPLAIN`, SQL 인젝션.
2. **분산 상태 · 동시성 · 크래시 창구:** `kill -9` 시 비종료 상태 고아 여부, 다중 레플리카 경합, Redis UUID 토큰+Lua 원자성, 스탬피드/TTL/키 충돌, Fencing/멱등성.
3. **장애 · 타임아웃 · 폴백 실실행:** 모든 `catch`·폴백 분기 실실행 가능성, 예외 삼킴·죽은 코드 여부, `429`/`5xx`/타임아웃/오염 응답 내성.
4. **API · 스키마 · 타입 · UI 계약:** `openapi.yaml` ↔ DTO ↔ Frontend TS 1:1 일치, 경계값/`null`, React 무한 렌더/언마운트 레이스.
5. **아키텍처 · ADR · 코드 문서 일치:** `Accepted` ADR ↔ 실제 구현 대조, `domain/` 순수 Java, 크로스 Feature 격리, 줄 수 상한, `@citelens-*`·문서 카드·인덱스 일치.
6. **테스트 자체 감사:** 해피패스 편중, tautological assertion, 과도한 모킹, DB/Redis 잔여 상태 오염, H2 혼입 차단.
7. **보안 · 시크릿 · 리소스 · Git 위생:** API 키/토큰/`.env` 유출, SSRF/입력 검증, 메모리/커넥션/페이로드 상한, 임시 산출물 혼입.

## 4. 필수 9대 Zero-Trust Stage-Gate 감사 체크리스트

1. **클린 빌드 및 패키징 무결성 (Clean Build & Packaging):**
   - Backend: `clean bootJar test --no-daemon` 실행으로 캐시 없는 클린 컴파일·단일 실행 JAR(`app.jar`, `-plain.jar` 혼재 금지)·deprecation 경고 0건·`Dockerfile`/`.dockerignore` 일치 확인.
   - Frontend: `npm run typecheck && npm run lint && npm test && npm run build` 전체 통과 확인.
2. **실런타임 · 실DB · 실캐시 증거 (Zero Infra Mocking):**
   - `Testcontainers`(PostgreSQL 16 + Redis 7) 실 컨테이너에서 Flyway 마이그레이션 적용, 핵심 쿼리 실제 PostgreSQL `EXPLAIN` 파싱 검증, Redis `PING`/round-trip 연결, HTTP(`MockMvc` 또는 실포트) `200 OK` 및 RFC 7807 `application/problem+json` 오류 응답(내부 예외 메시지 비노출) 검증.
3. **이중 아키텍처 · 감사 원장 게이트 (Dual Architecture & Ledger Gate):**
   - Python `validate_code_rules.py --strict` + `index_codebase.py --check` + `audit_tracker.py check --validate-ledger --strict-due` **AND** Java `ArchUnit` (`ArchitectureFitnessTest`) 모두 위반 **0건** 확인.
4. **API · 스키마 계약 드리프트 0건 (Contract Alignment):**
   - 구현된 모든 REST 엔드포인트·응답 DTO·오류 코드가 `docs/api/openapi.yaml`과 1:1 일치하는지 교차 대조한다.
5. **보안 · 시크릿 · 안티패턴 위생 (Security & Secret Hygiene):**
   - Tracked 소스(`backend/src`, `frontend/src`, `benchmarks`, `docs`, `.github`) 내 하드코딩 API 키/토큰/비밀번호, `.env` 유출, H2 인메모리 DB 혼입(`jdbc:h2`, `com.h2database`), SQL 문자열 연결, 민감 정보 API 응답 노출 **0건** 점검.
6. **핵심 경로 테스트 누락 차단 (Critical Path Test Coverage):**
   - `docs/code-map/DEPENDENCY_GRAPH.md` High Fan-In 표 및 신규 컴포넌트 목록을 대조해 핵심 진입점(Controller, Handler, Hook, View)에 자동화 테스트가 연결되어 있는지 확인한다.
7. **증거 기록 및 Git 위생 (Evidence & Git Hygiene):**
   - IDE/빌드 임시 산출물(`backend/bin/`, `backend/build/`, `node_modules/`, `dist/`)이 커밋 대상에 섞이지 않았는지 확인한다.
   - 감사에서 발견된 모든 결함(`F-01`, `F-02`, ...)과 수정 조치, 최종 재검증 수치를 `docs/audits/`, `docs/devlog/`, `WORK_DASHBOARD.md`에 기록하고 `AUDIT_LEDGER.json`을 갱신한 뒤 커밋한다.
8. **ADR ↔ 코드 구현 일치 감사 (ADR-to-Code Parity):**
   - `docs/adr/`에 `Accepted`로 기록된 기술 수단(Redis Lua 예산/Rate Limit, UUID 토큰+Lua 락 해제, 비-트랜잭션/`TransactionTemplate` 경계, 부분 인덱스, Outbox 비종료 상태 고아 회수 등)이 JVM 인메모리나 단순화 임시 대체물에 머물지 않고 실제 코드에 구현되어 있는지 대조한다.
9. **장애 · 폴백 · 복구 경로 실실행 증거 (Fault & Fallback Execution Evidence):**
   - 타임아웃(`57014`), 고아 상태 크래시 복구, 락 소유권 불일치 해제 거부, 분산 예산 하드캡 초과, Redis/LLM 장애 폴백 등 방어 `catch`·복구 분기가 `Testcontainers` / `WireMock` 회귀 테스트에서 실제로 실행되었음을 확인한다(해피패스 전용 검증 불가).
