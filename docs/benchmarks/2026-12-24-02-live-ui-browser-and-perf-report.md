# 2026-12-24 (02) — 라이브 E2E 성능 실측 및 브라우저 테스트 리포트

- **측정 일시:** `2026-12-24` (KST)
- **실행 경로:** `http://localhost:5173` (Vite 6.4.6 Proxy) → `citelens-api` (Spring Boot 3.3.6, Java 21, `-Xms256m -Xmx640m`, `cpus: 2.0`, `memory: 1024m`) → `pgvector/pgvector:pg16` (`cpus: 2.0`, `memory: 1536m`) + `redis:7-alpine` (`cpus: 0.5`, `memory: 256m`) + Live Gemini API (`gemini-3.5-flash-lite`, `gemini-helium`)
- **적재 데이터:** `seed-60-papers.json` (`llm_rag_agent` 실데이터 10편, 실제 인용 간선 14개)

---

## 1. 라이브 API E2E 성능 실측 (`http://localhost:5173` 프록시 경유)

| 구간 / API | 상태 | Cold (ms) | Warm / Redis HIT (ms) | Payload (B) | 비고 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/v1/system/meta` | `200` | `20.95` | - | `257` | `gemini-3.5-flash-lite / gemini-helium` |
| `GET /api/v1/papers` (`CS_AI`, `FWCI`, 동료심사 ON) | `200` | `24.19` | - | `6,083` | `10편` 반환 |
| `POST /api/v1/filter-assist/preview` (실제 Gemini 3종 + Dry-Run + 자동 완화) | `200` | `2,405.59` | **`21.57`** (**111.5×, -99.1%**) | `7,603` / `7,600` | `degradedMode=false`, Warm `cacheHits=[true, true, true]`, 완화 2~3회 동작 |
| `GET /api/v1/papers` (프리셋 조건 적용 후 검색) | `200` | **`7.34`** | - | `622` | `FOUNDATIONAL_LINEAGE` 키워드 `transformer attention mechanism` |
| `GET /api/v1/papers/4/dependency-tree?hops=2&maxNodes=30&direction=BACKWARD` | `200` | `11.89` | **`8.29`** | `931` | `nodes=2, edges=1`, `cacheHit: false → true` |
| `GET /api/v1/papers/4/dependency-tree?hops=2&maxNodes=30&direction=FORWARD` | `200` | `5.34` | **`3.27`** | `1,379` | `nodes=3, edges=2`, `cacheHit: false → true` (Chain-of-Thought 후속 인용 탐색) |
| `POST /api/v1/papers/4/lens/jobs` (`ABSTRACT_FALLBACK`, 실제 `gemini-helium`) | `200` | `4,142.12` | - | `298` | `status=DONE`, `retryCount=0`, `prompt_tokens=1,873`, `completion_tokens=943` |
| `GET /api/v1/papers/4/lens` | `200` | `25.13` | - | `4,568` | `ABSTRACT_ONLY`, **5축 전부 검증(`omitted=[]`)** |

---

## 2. `Testcontainers` PostgreSQL 16 양방향 CTE `EXPLAIN (ANALYZE, BUFFERS)` 발췌

### 2-1. `BACKWARD` (선행 근거 탐색 — `idx_citation_edges_forward_top_m`)
```text
n_plus_1_queries=124 (16.29ms) | cte_lateral_queries=1 (0.64ms)
->  Index Only Scan using idx_citation_edges_forward_top_m on citation_edges (actual time=0.005..0.008 rows=25 loops=1)
      Buffers: shared hit=3
->  Index Only Scan using idx_citation_edges_forward_top_m on citation_edges citation_edges_1 (actual time=0.000..0.000 rows=0 loops=30)
      Buffers: shared hit=37
Buffers: shared hit=40
Execution Time: 0.071 ms
```

### 2-2. `FORWARD` (후속 인용 탐색 — `idx_citation_edges_reverse_covering`)
```text
->  Index Scan using idx_citation_edges_reverse_covering on citation_edges (actual time=0.029..0.031 rows=12 loops=1)
      Index Cond: (cited_paper_id = '6'::bigint)
      Buffers: shared hit=2
->  Index Scan using idx_citation_edges_reverse_covering on citation_edges citation_edges_1 (actual time=0.000..0.000 rows=1 loops=24)
      Index Cond: (cited_paper_id = t.citing_paper_id)
      Buffers: shared hit=48
Buffers: shared hit=50
Execution Time: 0.118 ms
```

---

## 3. 브라우저 서브에이전트 E2E · 스크린샷 테스트 결과

- **상태:** **`BLOCKED` (WSL2 환경 Chrome/DevTools 미설치·미실행)**
- **원인 원문:**
  ```text
  Could not connect to Chrome. Check if Chrome is running and remote debugging is enabled by going to chrome://inspect/#remote-debugging.
  Cause: Could not find DevToolsActivePort for chrome at /home/choiw/.config/google-chrome/DevToolsActivePort
  Cause: ENOENT: no such file or directory, open '/home/choiw/.config/google-chrome/DevToolsActivePort'
  ```
- **참고:** `which google-chrome chromium chromium-browser firefox` 결과 설치된 브라우저 바이너리 없음. 규칙상 우회하지 않고 상태를 정직하게 기록함.
- **UI 캡처를 원할 경우 조치 방법:**
  1. Chrome에서 `chrome://inspect/#remote-debugging` 활성화 후 `DevToolsActivePort` 연결 상태에서 재요청하거나,
  2. 사용자가 `http://localhost:5173`을 직접 열어 확인(현재 `citelens-api`·`postgres`·`redis`·Vite 서버 모두 정상 기동 중).
- **대체 검증:** React Testing Library + Vitest 컴포넌트 테스트 **8파일 / 16케이스 통과** (`FilterAssist` 프리셋 적용 → `PaperSearch` 자동 검색/해제, `DependencyTree` 가이드·인스펙터·중심 전환·히스토리 이전/다음·`FORWARD` 토글·읽기 단계 이동, `researchNotebook` 병합·MD/BibTeX/CSV/JSON 내보내기).
