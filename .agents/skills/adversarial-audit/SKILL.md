---
name: adversarial-audit
description: 변동된 모든 코드·SQL·설정·계약·문서에 대해 '전면 불신(Assume-Broken)' 가정으로 주기적 강도 높은 적대적 차분 감사를 수행하고, 독립 실행 증거로 오류가 없음을 증명해 docs/audits/ 리포트와 AUDIT_LEDGER.json을 갱신한다. 주기적 감사 임계점 도달, 고위험 경로 수정, 마일스톤 단계 전환, 또는 사용자가 강도 높은 검토·감사를 요청할 때 반드시 따른다.
---

# CiteLens Periodic Adversarial Audit (`Assume-Broken`)

이 스킬은 변경된 모든 산출물을 **"신뢰할 수 없고 결함이 숨어 있다(Assume-Broken / Guilty-Until-Proven-Innocent)"**는 전제로 검토하고, 추정이나 과거 통과 기록 대신 **독립 실행 증거**로 오류 없음을 증명하기 위한 표준 감사 절차다.

## 발동 조건

- `python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py check --validate-ledger`가 `[AUDIT DUE]`를 보고할 때
- 프로덕션 변경 커밋 `>= 3`개, 변경 프로덕션 파일 `>= 6`개, 프로덕션 변경량(추가+삭제) `>= 250`줄, 또는 **고위험 경로 `>= 1`개**가 변경되었을 때
- 마일스톤 단계 전환(`Phase 0`, `Stage A~D`, `Stage 1~8`) 직전 또는 사용자가 강도 높은 검토·감사를 요청할 때

## 6단계 필수 실행 절차

### 1단계: 100% Diff 범위 추출 (샘플링 금지)
```bash
python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py scope
```
- 직전 감사 커밋(`docs/audits/AUDIT_LEDGER.json`의 `last_audited_commit`) 이후 커밋·스테이징·미커밋·미추적 변동 파일을 **단 1개도 누락 없이** 확보한다.
- 특정 파일만 골라 보거나 "단순 수정이니 생략"하는 행위를 금지한다.

### 2단계: 전면 불신 원칙 적용
- 모든 변동 파일과 diff hunk에 대해 **"이 변경이 운영·장애·동시성·보안·회귀 상황에서 어떻게 깨지는가?"**를 먼저 정의한다.
- `"문제없어 보인다"`, `"기존과 유사하다"`, `"해피패스가 통과했다"` 같은 비증거 서술을 금지한다.

### 3단계: 7대 적대적 공격 축 전수 점검
각 변동 파일의 특성에 해당하는 공격 축을 모두 적용해 공격 시나리오를 세운다.

1. **축 1 — DB · 트랜잭션 · SQL 실행계획:** `25P02` 중단 후 후속 SQL, `SET LOCAL` autocommit 소멸, 락/데드락, Flyway 비-트랜잭션 경계, 인덱스 무효화/`EXPLAIN (ANALYZE, BUFFERS)`, SQL 인젝션.
2. **축 2 — 분산 상태 · 동시성 · 크래시 창구:** `kill -9` 직후 모든 비종료 상태(`PENDING`/`PROCESSING`/`FAILED`) 고아 여부, 다중 레플리카 경합, Redis UUID 토큰 + Lua 원자 해제/차감, 캐시 스탬피드/TTL/키 충돌, Fencing/멱등성.
3. **축 3 — 장애 · 타임아웃 · 폴백 실실행:** 모든 `catch`·폴백 분기가 실제로 실행 가능한지, 예외가 잘못 삼켜지지 않는지, 죽은 방어 코드 여부, `429`/`5xx`/타임아웃/오염 응답 내성.
4. **축 4 — API · 스키마 · 타입 · UI 계약:** `docs/api/openapi.yaml` ↔ Backend DTO ↔ Frontend TS 1:1 일치, 경계값/`null`/빈 배열, React 무한 렌더링·언마운트 레이스.
5. **축 5 — 아키텍처 · ADR · 코드 문서 일치:** `Accepted` ADR ↔ 실제 구현 대조(임시 인메모리 대체 차단), `domain/` 순수 Java 21, 크로스 Feature 격리, 줄 수 상한(`Java 250`/`TS 220`), `@citelens-*` 헤더·문서 카드·인덱스 일치.
6. **축 6 — 테스트 자체 감사 (Audit the Tests):** 해피패스 편중, tautological assertion, 과도한 모킹, DB/Redis 잔여 상태 오염, H2 혼입, 방어 분기 미실행 여부.
7. **축 7 — 보안 · 시크릿 · 리소스 · Git 위생:** API 키/토큰/`.env` 유출, SSRF/입력 검증, 메모리/커넥션/페이로드 상한, 임시 산출물(`backend/bin/`, `node_modules/`, `docs/chat-raw/`) 혼입.

### 4단계: 독립 반증 및 실실행 검증
- 범위가 크거나 고위험 경로가 포함된 경우, 가능하면 별도 읽기 전용 `research` 서브에이전트에 diff 반증 검토를 위임해 자기 확증 편향을 줄인다.
- 변경 영역에 대응하는 실제 검증 명령을 직접 실행한다:
  - Backend: `./backend/gradlew -p backend clean bootJar test --no-daemon` (`ArchUnit` + `Testcontainers`)
  - Frontend: `npm run typecheck && npm run lint && npm test && npm run build`
  - Governance / ETL / Scripts: `validate_code_rules.py --strict`, `index_codebase.py --check`, 자체 회귀 스크립트
- 이전 턴이나 캐시된 결과에 의존하지 않고, **최신 실행 출력**을 증거로 인용한다.

### 5단계: 증거 매트릭스 리포트 작성
- [audit-report-template.md](./resources/audit-report-template.md) 양식으로 `docs/audits/YYYY-MM-DD-NN-<slug>.md`를 작성한다.
- 필수 섹션 5개(`## 1. 감사 범위`, `## 2. 전면 불신 공격 매트릭스`, `## 3. 발견 결함 및 수정 재검증`, `## 4. 독립 실행 증거`, `## 5. 최종 판정`)를 빠짐없이 채운다.
- 모든 변동 파일이 공격 매트릭스 표에 최소 1행 이상 등장해야 한다.

### 6단계: 결함 0건 수렴 및 원장(`AUDIT_LEDGER.json`) 기록
- 결함(`F-01`, `F-02`, ...)이 1건이라도 발견되면 수정 → 영향 범위 재실행 → 재감사로 **미해결 결함 0건**을 증명한다.
- 코드 커밋을 완료한 뒤 아래 명령으로 원장을 갱신한다(`findings-found > findings-fixed` 상태는 기본 차단됨).
```bash
python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py record \
  --report docs/audits/YYYY-MM-DD-NN-<slug>.md \
  --findings-found N \
  --findings-fixed N \
  --summary "핵심 감사 범위 및 검증 요약"
```
- 감사 리포트와 `docs/audits/AUDIT_LEDGER.json`을 커밋하고, `audit_tracker.py check --validate-ledger --strict-due` 종료 코드 **`0`**을 확인한다.
