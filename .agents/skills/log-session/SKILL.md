---
name: log-session
description: 현재 채팅 세션에서 나눈 논의 내용, 사용자 질문과 피드백, 코드 변경사항, 테스트·벤치마크 검증 결과를 포트폴리오용 개발 일지(docs/devlog), 벤치마크 리포트(docs/benchmarks), ADR(docs/adr), 로컬 채팅 원문(docs/chat-raw)으로 저장·갱신한다. 코드 변경/테스트 완료 시 자동 실행되거나 사용자가 /log-session을 호출할 때 사용한다.
---

# Session, Test & Chat Logging Procedure

이 절차는 다음 세 경우에 실행된다.
1. **상시 자동 실행 (`GEMINI.md` 규칙):** 프로젝트 파일 수정·생성이나 테스트·벤치마크 실행이 포함된 작업을 마무리할 때
2. **누락 방지 훅 실행 (`.agents/hooks.json` `Stop` 훅):** 파일 변경 또는 테스트 실행 후 `docs/devlog/` 갱신이 누락된 채 턴이 종료되려 할 때
3. **수동 호출 (`/log-session`):** 코드 변경 없는 설계 논의 세션을 일지로 남기거나, 마일스톤 완료 시 Planning 아티팩트까지 확정 보관할 때

---

## 1. 기존 세션 일지 확인(Upsert) 또는 신규 파일 순번 결정
1. `git status` 및 `git diff --stat`을 실행하여 수정·추가·삭제된 파일 목록을 파악한다.
2. `docs/devlog/` 내에 현재 대화의 **`Conversation ID` (`세션 ID: \`<CONVERSATION_ID>\``)**가 기록된 동일 주제의 일지가 이미 있는지 확인한다.
   - **이미 존재하는 경우:** 새 파일을 중복 생성하지 않고 **기존 일지 파일을 최신 상태로 누적 갱신(Upsert)**한다(추가된 Q&A 의사결정, 추가 수정 파일, 새 테스트·벤치마크 결과 반영).
   - **없는 경우(또는 완전히 새로운 독립 작업으로 전환된 경우):** 오늘 날짜(`YYYY-MM-DD`) 기준 다음 순번(`NN`: `01`, `02`, ...)으로 `docs/devlog/YYYY-MM-DD-NN-작업주제.md`를 새로 생성한다.

## 2. 개발 일지 작성 및 갱신 (`docs/devlog/YYYY-MM-DD-NN-작업주제.md`)
[devlog-template.md](./resources/devlog-template.md) 양식을 참고해 상단 메타데이터에 **`세션 ID`**를 명시하고 아래 **5개 필수 섹션**을 빠짐없이 작성한다.

1. **작업 목표:** 해결하려던 요구사항(`FR-xxx`, `NFR-xx`, 대상 마일스톤 버전 포함)과 사용자의 원래 의도
2. **채팅 Q&A 및 의사결정 로그:** 사용자가 던진 핵심 질문, AI의 초기 제안, 사용자가 반박·수정·기각하거나 최종 채택한 판단 근거를 시간순으로 누적 정리
3. **구현 및 변경 내역:** 수정/생성된 파일 경로와 핵심 로직·스키마·설정 변경 요약
4. **검증 및 수치 (상세 테스트 기록):** 실행한 테스트 명령어, 단위·통합 테스트 통과 여부, 에러 재현 및 해결 로그, 개선 전후 정량 지표(`EXPLAIN (ANALYZE, BUFFERS)`, `k6` `p95`/TPS, 429 에러 건수 등 — 미실행 시 `"미측정 - 다음 단계 예정"` 및 예정 검증 방법 명시)
5. **다음 작업 (Next Step):** 이어서 진행할 후속 할 일 체크리스트

## 3. 상세 테스트·벤치마크 원문 분리 보관 (해당 시)
- 세션 중 `EXPLAIN (ANALYZE, BUFFERS)` 쿼리 실행 계획, `k6` 부하 결과, `WireMock` 장애 주입 리포트, 대규모 테스트 콘솔 로그 등 분량이 큰 정량 근거가 생성되었다면 [benchmark-template.md](./resources/benchmark-template.md) 양식으로 `docs/benchmarks/YYYY-MM-DD-NN-측정주제.md`에 원문을 저장하고 `devlog`에서 링크한다.

## 4. 아키텍처 의사결정 기록 (ADR, 해당 시)
- 중요한 기술 선택, 라이브러리 도입, DB 스키마/인덱스 변경, 트레이드오프 결정이 있었다면 [adr-template.md](./resources/adr-template.md) 양식으로 `docs/adr/NNN-결정제목.md` 파일을 생성하거나 갱신한다 (`docs/프로젝트기획.md` 9장의 초기 `ADR-001~005` 번호 체계 준수 및 **향후 전환 임계점 수치** 필수 포함).

## 5. 채팅 원문(`docs/chat-raw/`) 및 아티팩트(`docs/artifacts/`) 백업
- `.agents/hooks.json`의 `Stop` 훅([stop_hook.py](./scripts/stop_hook.py))이 매 턴 종료 시 자동으로 `docs/chat-raw/`에 최신 대화 원문을 마스킹 백업한다.
- 수동으로 `/log-session`을 호출했거나 마일스톤 `/plan` 아티팩트(`implementation_plan.md`, `walkthrough.md`, `task.md`)를 프로젝트 `docs/artifacts/`에 복사해야 할 때는 아래 명령을 실행한다.
  ```bash
  python3 .agents/skills/log-session/scripts/export_session.py \
    --conv-id <CONVERSATION_ID> \
    --slug YYYY-MM-DD-NN-작업주제 \
    --include-tools \
    --copy-artifacts
  ```

## 6. 루트 대시보드 동기화, 민감 정보 점검 및 결과 보고
1. 프로젝트 루트의 `WORK_DASHBOARD.md`(자동 메트릭 블록 + 요구사항 현황판 + 작업 과정 타임라인)가 이번 턴 작업 내용과 최신 검증 결과로 갱신되었는지 확인한다.
2. 저장된 문서(`WORK_DASHBOARD.md`, `docs/devlog/`, `docs/adr/`, `docs/benchmarks/`, `docs/artifacts/`)에 API 키, 토큰, 비밀번호, `.env` 실제 값이 포함되지 않았는지 자체 점검한다.
3. 생성 또는 갱신된 기록 파일 링크를 응답 하단에 간결하게 안내한다.
