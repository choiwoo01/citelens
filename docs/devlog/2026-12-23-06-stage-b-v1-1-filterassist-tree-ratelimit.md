# 개발 일지 06 — Stage B (`v1.1`): 필터 프리셋·의존성 트리·Rate Limiter·UI 통합 및 Zero-Trust 감사

- **일자:** `2026-12-23`
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **범위:** CI 핫픽스(`a9b5529`) + Stage B Checkpoint 1(`79c625d`) + Slices 3·4(`filterassist` + `v1.1` UI + `EXP-02`)
- **벤치마크 원문:** [2026-12-23-03-exp02-exp03-v1-1-stage-b.md](../benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md)

---

## 1. 요구사항 및 설계 의도
- GitHub Actions 백엔드 CI의 `gradle-wrapper.jar` 누락 오류 해결(`.gitignore` 규칙 수정 + JAR 커밋).
- **`FR-501`:** 외부 학술 API 중앙 제어용 Redis Lua 토큰 버킷 Rate Limiter 및 DBLP CS/AI Spoke 어댑터(Resilience4j `CircuitBreaker`/`Bulkhead`).
- **`FR-301~302`:** `WITH RECURSIVE ... CYCLE` + `CROSS JOIN LATERAL` Top-M + 조상 철회/우려/프리프린트 오염 집계 + Redis 서브그래프 캐시 + React Flow/Dagre UI.
- **`FR-201~203`:** 화이트리스트 `FilterPresetAst` + `gemini-3.5-flash-lite`(`thinkingLevel=minimal`, `responseJsonSchema`, 서킷 브레이커) + 규칙 기반 폴백 + `statement_timeout`·`LIMIT 1001` Dry-Run + 스탬피드 방지 Redis 해시 캐시 + 3단계 자동 완화(`RETRACTED` 제외 불변).

---

## 2. 가설 → 지표 → 실패/수정 인과 로그

| 단계 | 가설 | 관측 지표 / 문제 발견 | 수정 조치 및 결과 |
| --- | --- | --- | --- |
| CI 핫픽스 | GitHub Actions 실패는 래퍼 JAR 미추적 때문 | `.gitignore`에서 `!gradle/wrapper/gradle-wrapper.jar`가 `*.jar`보다 위에 있고 경로가 상대 경로 불일치 | `!**/gradle/wrapper/gradle-wrapper.jar`를 `*.jar` 아래로 이동 후 `backend/gradle/wrapper/gradle-wrapper.jar`(`47,505 B`) 커밋(`a9b5529`) |
| Testcontainers 안정화 | 클래스 간 포트 종료 오류 | `@Testcontainers` + `@Container static`이 클래스 종료 시 컨테이너를 내려 Spring 캐시 컨텍스트와 충돌 | **Singleton Container Pattern** (`static { POSTGRES.start(); REDIS.start(); }`, Ryuk 정리) 전환 → `34s → 19s`, 안정 통과(`79c625d`) |
| `EXP-02` 시드 오류 | `excludedRetractedCount > 0` 검증 실패 | 초회 시드에서 `RETRACTED`를 `g > 2700`(키워드 미포함 구간)에 몰아넣어 `retrieval` 기준 `0`건 반환 | `g % 10 = 9` 균등 분산으로 수정해 프리프린트·철회 제외 집계 검증 통과 |
| `EXP-02` 플래너 선택성 | `search_vector`는 항상 `idx_papers_peer_reviewed_fts`를 탈 것이다 | `3,000편` 소규모 테이블에서는 2%(`60편`) 선택도도 157페이지 `Seq Scan` 선택; SQL 단독과 4왕복 서비스/HTTP E2E를 섞어 측정해 비교가 왜곡됨 | `EXP-01B`와 동일한 **`10,000편`** 규모에서 선택적(`sparsequant`, 20편) **플래너 힌트 없이 `Bitmap Index Scan on idx_papers_peer_reviewed_fts`** 확인(`0.567ms`, `hit=170`), 광범위(`retrieval`, 4,886편) **`LIMIT 1001` 조기 종료 `Seq Scan`**(`5.133 → 0.801ms`, `hit=523 → 76`) 증명. `CL-FLT-AOU-002.md` 오타(`idx_papers_peer_reviewed_search_vector` → `idx_papers_peer_reviewed_fts`) 수정 |
| `FilterAssistPanel` 테스트 | `/기초 계보/` 정규식이 유일 매칭될 것 | 카드 제목(`기초 계보 (고인용 선행 연구)`)과 rationale(`기초 계보 설명`)에 동시 매칭 | 전체 제목 정규식(`/기초 계보 \(고인용 선행 연구\)/`)으로 수정 → **10/10 통과** |

---

## 3. 주요 추가·변경 컴포넌트
- **Checkpoint 1 (`79c625d`):** `CL-ING-POU-004`, `CL-ING-AOU-008`(Redis Lua), `CL-ING-AOU-009`(DBLP), `dependencytree` 백엔드 14종(`CL-TRE-*`).
- **Slice 3 (`filterassist` 백엔드 19종):** `CL-FLT-DOM-001~008`, `CL-FLT-PIN-001`, `CL-FLT-POU-001~003`, `CL-FLT-APP-001`, `CL-FLT-AOU-001~003`, `CL-FLT-AIN-001~002`, `CL-FLT-CFG-001`.
- **Slice 4 (`v1.1` 프론트엔드 7종 + 2수정):** `treeTypes.ts`(오염 집계·동료심사 동기화), `treeApi.ts`, `useDependencyTree.ts`(Dagre+React Flow), `DependencyTreePanel.tsx`, `filterAssistTypes.ts`, `filterAssistApi.ts`, `useFilterAssist.ts`, `FilterAssistPanel.tsx`, `App.tsx`.
- **계약/문서:** `docs/api/openapi.yaml`(`0.5.0-v1.1`), `docs/code-map/modules/filterassist/_FEATURE.md` 및 신규 문서 카드 26장.

---

## 4. 7대 Zero-Trust Stage-Gate Audit 결과 (`Stage B / v1.1`)
1. **클린 빌드·패키징:** `clean bootJar test --no-daemon` **`BUILD SUCCESSFUL in 20s`**, 단일 `app.jar` (`68,163,378 B`, `-plain.jar` 없음), deprecation 경고 `0건`.
2. **실런타임·실DB·실캐시:** `Testcontainers` PostgreSQL `16.16` + Redis `7` (`Swap: 0B`), Flyway `V1~V5` 적용, `EXP-02`·`EXP-03` 실제 `EXPLAIN (ANALYZE, BUFFERS)` 발췌, `400` RFC 7807 / `429` 폴백(API 키 비노출) 검증.
3. **이중 아키텍처 게이트:** Python `validate_code_rules.py --strict` · `--check` (**`127/127`**, 위반 `0건`) + Java `ArchitectureFitnessTest` (**`10/10`**).
4. **API 계약 1:1 일치:** `POST /api/v1/filter-assist/preview` · `GET /api/v1/papers/{paperId}/dependency-tree` 응답 DTO가 `openapi.yaml`(`0.5.0-v1.1`) 및 TS 모델과 완전 일치.
5. **보안·H2·시크릿 위생:** `jdbc:h2`/`com.h2database`/하드코딩 키/`TS any` **`0건`**, `components/` 직접 `fetch` **`0건`**.
6. **테스트 현황:** Backend **`55/55` 통과** (`0 fail, 0 err, 0 skip`; 10k `EXP-02` 재검증 포함), Frontend `typecheck` · `lint` · `vitest` **`6 files / 10 tests (998ms)`** · `vite build` (`400.15 kB / gzip 131.25 kB`, CSS `15.87 kB`).
7. **Git 위생:** `.env`, `backend/bin/`, `docs/chat-raw/` 제외 확인, `.githooks/pre-commit` 통과 후 커밋·푸시.
