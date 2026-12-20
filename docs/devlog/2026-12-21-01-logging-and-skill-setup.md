# [2026-12-21-01] 작업·테스트·채팅 통합 자동 기록 체계(`GEMINI.md` + `Stop` Hook + `/log-session`) 구축

- **작성일:** 2026-12-21
- **세션 ID:** `c2ab1f56-9b16-4ceb-bb4f-4797e84bf6b1`
- **대상 버전 / 마일스톤:** Phase 0 (프로젝트 기반 세팅)
- **관련 요구사항:** `NFR-06` (관측성 및 아키텍처 진화 추적)
- **관련 ADR / 벤치마크:** `docs/프로젝트기획.md` 9장 초기 ADR 기준선 참조

---

## 1. 작업 목표
- Antigravity IDE의 내부 아티팩트·대화 기록(`~/.gemini/antigravity/brain/<대화ID>/`)이 프로젝트 Git 저장소에 자동으로 남지 않는 한계를 해결하기 위해, 사용자가 `/log-session` 입력을 깜빡하더라도 이 프로젝트 폴더에서 수행하는 모든 구현·트러블슈팅·테스트 및 벤치마크 수치가 누락 없이 자동 기록되는 **상시 규칙 + 라이프사이클 훅 + 마감 스킬** 체계를 구축한다.

## 2. 채팅 Q&A 및 의사결정 로그
1. **[정제된 포트폴리오 근거 vs 날것의 채팅 원문 분리]**
   - **사용자 의도:** GitHub 저장소에는 포트폴리오 근거(`devlog`, `adr`, `benchmarks`, `artifacts`)만 깔끔하게 버전 관리하고, 민감 정보나 시행착오가 섞일 수 있는 원문 덤프(`chat-raw`)는 로컬에만 보관하길 원함.
   - **구현 및 보강:** `.gitignore`에 `.env*` 및 `docs/chat-raw/`를 등록해 원문 유출을 차단하고, 정제 문서는 표준 템플릿(`resources/*.md`)으로 일관성을 강제함.
2. **[Antigravity IDE 채팅 원문(`transcript_full.jsonl`) 자동 추출 연동]**
   - **검토 내용:** 가이드 초안에서는 CLI(`agy`)에서만 `transcript_full.jsonl`이 남는 것으로 가정했으나, 실제 Antigravity IDE 환경 점검 결과 `~/.gemini/antigravity/brain/<대화ID>/.system_generated/logs/transcript_full.jsonl`에도 전체 입력·응답·도구 호출 기록이 실시간 저장됨을 확인함.
   - **최종 결정:** `.agents/skills/log-session/scripts/export_session.py` 헬퍼 스크립트를 추가하여 IDE에서도 원문 질의응답과 Planning 아티팩트(`implementation_plan.md`, `walkthrough.md`, `task.md`)를 민감 정보 마스킹과 함께 백업하도록 자동화함.
3. **[Git 저장소 루트 초기화]**
   - **판단 근거:** Antigravity의 커스터마이징 탐색기(`.agents/`, `GEMINI.md`, `hooks.json`)가 하위 폴더 작업 시 `.git`을 기준으로 저장소 루트를 탐색하므로 `git init -b main`을 함께 수행함.
4. **[/log-session을 까먹고 입력하지 않아도 항상 자동 작동하는 구조로 고도화]**
   - **사용자 질문/의도:** 매번 작업 끝에 `/log-session`을 직접 입력하는 것을 잊어버려도 프로젝트 폴더 내에서 항상 자동으로 기록 스킬이 동작하도록 만들 수 있는지 질문함.
   - **검토 대안:**
     - *대안 A (`GEMINI.md` 텍스트 규칙에만 의존):* 구현은 간단하지만 대화가 길어지면 모델이 기록 단계를 건너뛰거나, 사용자가 채팅창을 바로 닫을 때 원문이 누락될 수 있음.
     - *대안 B (매 턴 무조건 신규 `devlog` 파일 생성):* 코드 변경 없는 단순 개념 질문에도 일지 파일이 남발되어 포트폴리오 가독성이 저하됨.
     - *대안 C (채택 — `GEMINI.md` 상시 자동 규칙 + `.agents/hooks.json` `Stop` 훅 물리 안전망 + 세션 ID 누적 Upsert):*
       1. `GEMINI.md`에서 파일 변경이나 테스트·벤치마크 실행이 포함된 턴 종료 시 `/log-session` 호출 없이도 동일 세션(`Conversation ID`)의 `docs/devlog/`를 능동 생성·누적 갱신하도록 강제함.
       2. `.agents/hooks.json`의 `Stop` 라이프사이클 훅(`stop_hook.py`)이 **매 턴 종료 시 토큰 소모 없이 `docs/chat-raw/` 원문을 자동 동기화**하고, 만약 작업·테스트(`write_file`, `edit_file`, `gradlew`, `k6`, `EXPLAIN ANALYZE` 등)가 있었는데도 `docs/devlog/` 갱신이 빠졌다면 `"decision": "continue"`를 반환해 에이전트가 자동으로 일지를 기록하고 종료하도록 물리적으로 보장함(턴당 최대 1회 멱등 가드 적용).

## 3. 구현 및 변경 내역
- `GEMINI.md`: 수동 `/log-session` 입력 없이도 작업·테스트 완료 시 상시 자동 기록 및 세션 ID 기반 누적 갱신(Upsert)하도록 규칙 강화
- `.agents/hooks.json`: 매 턴 종료 시 실행되는 `auto-log-session` `Stop` 라이프사이클 훅 등록
- `.agents/skills/log-session/scripts/stop_hook.py`:
  - 매 턴 `transcript_full.jsonl` → `docs/chat-raw/` 실시간 자동 마스킹 동기화(세션 일지 존재 시 동일 슬러그 파일명으로 자동 매칭)
  - 프로젝트 파일 수정 및 테스트/벤치마크 실행 감지 시 `docs/devlog/` 미갱신 여부를 검사해 자동 보완(`"decision": "continue"`) 트리거 및 무한 루프 방지(`continuationActive` + `step_index` 상태 파일 2중 멱등성) 구현
- `.agents/skills/log-session/scripts/export_session.py`: Antigravity `transcript_full.jsonl` 변환, 아티팩트 복사(`--copy-artifacts`), 시크릿 정규식 마스킹 구현
- `.agents/skills/log-session/SKILL.md` 및 `resources/{devlog,adr,benchmark}-template.md`: `세션 ID` 메타데이터 및 누적 갱신(Upsert) 절차 반영
- `.gitignore`: `.env*`, `docs/chat-raw/` 및 Java/Spring Boot·React 빌드 산출물 제외 설정

## 4. 검증 및 수치 (테스트 기록)
- **실행 명령어:**
  ```bash
  # 1) 원문 추출 및 폴더·gitignore 검증
  python3 .agents/skills/log-session/scripts/export_session.py \
    --conv-id c2ab1f56-9b16-4ceb-bb4f-4797e84bf6b1 \
    --slug 2026-12-21-01-logging-and-skill-setup \
    --include-tools --copy-artifacts

  # 2) Stop 라이프사이클 훅 5개 분기 자동화 검증 (cwd=.agents 기준)
  # - Case A: 파일 수정 후 devlog 미갱신 -> decision == "continue"
  # - Case A2: 동일 유저 턴 재호출 멱등성 -> decision == "stop"
  # - Case B: continuationActive=true 루프 방지 -> decision == "stop"
  # - Case C: 단순 읽기 전용 Q&A 턴 -> decision == "stop" (chat-raw 백업만 수행)
  # - Case D: k6 run 부하 테스트 실행 후 devlog 미갱신 -> decision == "continue"
  git status -uall
  ```
- **단위·통합 검증 결과:**
  - `stop_hook.py` 5개 핵심 시나리오 어설션 테스트 **5/5 통과 (`ALL 5 HOOK ASSERTIONS PASSED!`)**
  - 일지 갱신 직후 라이브 트랜스크립트 재검증 시 `devlog_updated=True`를 인식해 정상 종료(`decision == "stop"`) 및 `docs/chat-raw/2026-12-21-01-logging-and-skill-setup-raw.md` 자동 최신화 확인
  - `git status -uall` 기준 `docs/chat-raw/` 추적 제외 100% 정상 동작
- **에러 재현 및 트러블슈팅 로그:**
  - `.agents/hooks.json` 실행 시 프로세스 작업 디렉터리가 프로젝트 루트가 아닌 `.agents/`로 설정되는 Antigravity 훅 규약을 사전에 확인하여 상대 경로(`./skills/log-session/scripts/stop_hook.py`) 및 `Path(__file__).resolve().parents[4]` 루트 해석으로 경로 오류를 예방함.

## 5. 다음 작업 (Next Step)
- [ ] `Phase 0` 산출물 확정: 초기 핵심 아키텍처 의사결정 `ADR-001` ~ `ADR-005` 개별 문서화 (`docs/adr/`)
- [ ] PostgreSQL 16 물리 DDL 스크립트(Flyway 마이그레이션 기준선) 및 OpenAPI 계약 초안 고정
- [ ] 첫 번째 Git 초기 커밋 생성
