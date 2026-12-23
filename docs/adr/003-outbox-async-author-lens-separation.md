# ADR-003: Transactional Outbox 기반 저자 관점 비동기 분리 및 `prompt_version` 버전 관리

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** v1.1 ~ v1.2 (v1.0은 초록 기반 동기 Baseline 측정 후 전환)
- **관련 요구사항:** `FR-401`, `FR-402`, `FR-502`, `NFR-04`, `NFR-05`, `NFR-06`

---

## 1. 배경 및 문제 상황 (Context)
- GROBID PDF 파싱 + LLM 5축 저자 관점 추출은 건당 10~25초가 소요되고 타임아웃·`429`·형식 오류가 빈번한 비결정적 외부 I/O 작업이다.
- 조회(GET) 요청 시점에 LLM을 동기 호출하면 스레드/HikariCP 커넥션 풀이 고갈되고, 프롬프트 수정 시 기존 결과와 신버전 결과의 품질·비용 비교(회귀 추적)가 불가능해진다.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): 읽기/쓰기 경로 분리 + PostgreSQL `outbox_events` (`FOR UPDATE SKIP LOCKED`) + `schema_version`/`prompt_version`/`model_name` 버전 관리**
   - 작업 등록(`analysis_jobs`)과 이벤트 발행(`outbox_events`)을 동일 로컬 DB 트랜잭션으로 원자 처리한 뒤 즉시 `202 Accepted` 반환; 워커가 별도 실행 경로에서 GROBID/LLM을 호출해 `paper_lenses`에 저장한다.
2. **대안 B (기각): 조회 API에서 LLM 동기 직접 호출**
   - 응답 지연 급증, 외부 LLM 장애 전파, 중복 호출 과금 폭발이 발생해 포트폴리오 목표(`NFR-05` 99%+ 가용성)에 정면으로 위배된다.
3. **대안 C (보류): 초기부터 Kafka / RabbitMQ 메시지 브로커 도입**
   - 로컬/Cloud Run 환경에서 추가 브로커 메모리·운영 비용과 Dual-Write 정합성 문제가 발생하며, 현재 처리량에서는 PostgreSQL Outbox로 충분함.

## 3. 결정 사항 및 근거 (Decision)
- 저자 관점 생성(쓰기)과 조회(읽기)를 완전히 분리하고, `v1.0`의 동기 Baseline을 측정한 뒤 `v1.1~v1.2`에서 Transactional Outbox + 비동기 워커로 전환한다(`EXP-05`).
- `paper_lenses` 및 `analysis_jobs` 모두 **`schema_version` + `prompt_version` + `model_name`**을 기록해 프롬프트 변경 전후 파싱 성공률·검증 통과율·1,000요청당 토큰 비용을 비교한다.
- 최대 3회 지수 백오프(`10s → 30s → 90s`) 재시도 초과 작업은 사유 코드와 함께 `DLQ` 상태로 격리한다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - 외부 브로커 무설치 상태에서 DB 트랜잭션과 이벤트 발행의 원자성(At-least-once) 100% 보장
  - LLM·GROBID 장애 시에도 기존 논문 검색·의존성 트리 조회 API 가용성 99% 이상 유지
  - 프롬프트/모델 교체 시 기존 캐시 결과와 충돌 없이 버전별 A/B 품질·비용 비교 가능
- **감수하는 한계/비용 (Cons & Risks):**
  - 폴링 주기만큼의 미세한 비동기 착수 지연(수백 ms ~ 수초)이 존재
  - 높은 동시성에서 `outbox_events` 폴링 쿼리가 DB CPU 및 테이블 블로트(Dead Tuple)를 유발할 수 있음

## 5. 향후 전환 트리거 (Evolution Threshold)
- 동시 분석 요청 증가로 **Outbox 폴링 지연이 5초를 초과**하거나 DB CPU 경합/Autovacuum 지연이 관측되면 **`Redis Streams` 또는 `RabbitMQ` 컨슈머 그룹**으로 이관한다.
