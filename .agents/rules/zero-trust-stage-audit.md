---
trigger: always_on
description: CiteLens 주요 단계 전환 및 마일스톤 커밋 전 필수 Zero-Trust Stage-Gate Audit (9대 독립 증거 검증) 규칙
---

# CiteLens Zero-Trust Stage-Gate Audit Rules

모든 주요 단계 전환 및 마일스톤 커밋(`Phase 0 → v1.0 스캐폴딩 → v1.0 핵심 기능 → v1.1 → v1.2 → v2.0`) 직전에는 **제로트러스트(Zero-Trust) 감사**를 반드시 수행한다.

> **핵심 원칙:** 이전 단계의 "통과" 보고, 캐시된 빌드 결과, 목(Mock) 단위 테스트, 문서상 주장을 절대 그대로 신뢰하지 않는다. 매 게이트마다 **클린 빌드 · 실런타임 · 계약 일치 · 보안 · 회귀**를 독립된 최신 증거로 재증명한다.

## 필수 9대 Zero-Trust 감사 체크리스트

1. **클린 빌드 및 패키징 무결성 (Clean Build & Packaging):**
   - Backend: `clean bootJar test --no-daemon` 실행으로 캐시 없는 클린 컴파일·단일 실행 JAR(`app.jar`, `-plain.jar` 혼재 금지)·deprecation 경고 0건·`Dockerfile`/`.dockerignore` 일치 확인.
   - Frontend: `npm run typecheck && npm run lint && npm test && npm run build` 전체 통과 확인.
2. **실런타임 · 실DB · 실캐시 증거 (Zero Infra Mocking):**
   - `Testcontainers`(PostgreSQL 16 + Redis 7) 실 컨테이너에서 Flyway 마이그레이션 적용, 핵심 쿼리 실제 PostgreSQL `EXPLAIN` 파싱 검증, Redis `PING`/round-trip 연결, HTTP(`MockMvc` 또는 실포트) `200 OK` 및 RFC 7807 `application/problem+json` 오류 응답(내부 예외 메시지 비노출) 검증.
3. **이중 아키텍처 게이트 (Dual Architecture Gate):**
   - Python `validate_code_rules.py --strict` + `index_codebase.py --check` **AND** Java `ArchUnit` (`ArchitectureFitnessTest`) 양쪽 모두 위반 **0건** 확인.
4. **API · 스키마 계약 드리프트 0건 (Contract Alignment):**
   - 구현된 모든 REST 엔드포인트·응답 DTO·오류 코드가 `docs/api/openapi.yaml`과 1:1 일치하는지 교차 대조한다.
5. **보안 · 시크릿 · 안티패턴 위생 (Security & Secret Hygiene):**
   -Tracked 소스(`backend/src`, `frontend/src`, `benchmarks`, `docs`, `.github`) 내 하드코딩 API 키/토큰/비밀번호, `.env` 유출, H2 인메모리 DB 혼입(`jdbc:h2`, `com.h2database`), SQL 문자열 연결, 민감 정보 API 응답 노출 **0건** 점검.
6. **핵심 경로 테스트 누락 차단 (Critical Path Test Coverage):**
   - `docs/code-map/DEPENDENCY_GRAPH.md` High Fan-In 표 및 신규 컴포넌트 목록을 대조해 핵심 진입점(Controller, Handler, Hook, View)에 자동화 테스트가 연결되어 있는지 확인한다.
7. **증거 기록 및 Git 위생 (Evidence & Git Hygiene):**
   - IDE/빌드 임시 산출물(`backend/bin/`, `backend/build/`, `node_modules/`, `dist/`)이 커밋 대상에 섞이지 않았는지 확인한다.
   - 감사에서 발견된 모든 결함(`F-01`, `F-02`, ...)과 수정 조치, 최종 재검증 수치를 `docs/devlog/`와 `WORK_DASHBOARD.md`에 기록한 뒤 커밋한다.
8. **ADR ↔ 코드 구현 일치 감사 (ADR-to-Code Parity):**
   - `docs/adr/`에 `Accepted`로 기록된 기술 수단(Redis Lua 예산/Rate Limit, UUID 토큰+Lua 락 해제, 비-트랜잭션/`TransactionTemplate` 경계, 부분 인덱스, Outbox 비종료 상태 고아 회수 등)이 JVM 인메모리나 단순화 임시 대체물에 머물지 않고 실제 코드에 구현되어 있는지 대조한다.
9. **장애 · 폴백 · 복구 경로 실실행 증거 (Fault & Fallback Execution Evidence):**
   - 타임아웃(`57014`), 고아 상태 크래시 복구, 락 소유권 불일치 해제 거부, 분산 예산 하드캡 초과, Redis/LLM 장애 폴백 등 방어 `catch`·복구 분기가 `Testcontainers` / `WireMock` 회귀 테스트에서 실제로 실행되었음을 확인한다(해피패스 전용 검증 불가).
