# [2026-12-23-02] `v1.0` 스캐폴딩(B 그룹) 구축 및 실DB(`Testcontainers` + `ArchUnit` + `Vitest`) 검증

- **작성일:** 2026-12-23
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `v1.0` 스캐폴딩 (B 그룹)
- **관련 요구사항:** `INFRA`, `SHARED`, `NFR-03`, `NFR-05`, `NFR-06` (초기 타입 계약: `FR-101`, `FR-301`, `FR-302`, `FR-401`, `FR-402`)
- **관련 ADR / 벤치마크:** [`ADR-001`](../adr/001-single-postgresql-unified-store.md), [`ADR-003`](../adr/003-outbox-async-author-lens-separation.md), [`golden-20-papers-rubric.md`](../benchmarks/golden-20-papers-rubric.md)

---

## 1. 작업 목표
- `Phase 0` 기준선 커밋(`660e1aa`) 완료 후, `v1.0` 핵심 기능(`FR-101`, `FR-102`, `FR-401`) 구현에 바로 진입할 수 있는 **백엔드(Java 21 + Spring Boot 3.3+ + Gradle Wrapper + ArchUnit + Testcontainers + OpenTelemetry + Dockerfile)**, **프론트엔드(Vite + React 18 + TS `strict` + React Flow + Dagre + Vitest)**, **`benchmarks/` 재현 패키지 골격**, **GitHub Actions CI(`.github/workflows/ci.yml`)**를 구축하고 실DB 검증까지 통과한다.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그
1. **[Docker Engine 29.10.2 ↔ Spring Boot 3.3.6 기본 Testcontainers API 버전 불일치]**
   - **가설 (Hypothesis):** `Phase 0`에서 작성한 Flyway `V1~V4` SQL 마이그레이션이 실제 PostgreSQL 16 컨테이너에서 무오류로 적용되고 `pg_trgm` 확장 및 10개 핵심 인덱스가 생성된다.
   - **관측 지표 / 실패 원인:** 첫 `./gradlew test` 실행에서 `:compileJava`, `:compileTestJava`, `PaperIdUnitTest`(4/4), `ArchitectureFitnessTest`(7/7)는 모두 통과했으나 `FlywayMigrationIntegrationTest > initializationError`가 `UnixSocketClientProviderStrategy: BadRequestException (Status 400)`으로 실패함. `docker version` 확인 결과 서버 API `1.57 / min=1.40` (Docker Engine 29.x)이며, Spring Boot `3.3.6` 기본 Testcontainers가 구 API `1.32`를 전송해 거부됨.
   - **최종 결정 및 수정 근거:** 로컬 `min-api-version` 하향 우회(CI 재현 불가) 대신 `backend/build.gradle.kts`에 `extra["testcontainers.version"] = "1.21.4"`를 명시해 Docker Engine 29.x API를 네이티브 지원하도록 근본 해결함. 재실행 시 `FlywayMigrationIntegrationTest`가 실 PostgreSQL 16 + Redis 7 컨테이너에서 `V1~V4`를 무오류 통과함(`23.859s`).
2. **[양방향 크로스스택 자동 링크 실전 증명]**
   - **최종 결정:** `GET /api/v1/system/meta`를 백엔드 `CL-SHR-AIN-002`(`SystemMetaController`)와 프론트엔드 `CL-SHR-API-001`(`httpClient.ts`) 양쪽에 구현하고 `@citelens-endpoints`로 연결함. `query_index.py --id CL-SHR-AIN-002` 결과 `cross_stack: CL-SHR-API-001 (shared_endpoint:GET /api/v1/system/meta)` 자동 연결과 테스트 파일 매칭이 정상 동작함을 실측함.
3. **[`domain` 순수 Java 21 유지 — `ErrorCode` 정수 HTTP 상태]**
   - **최종 결정:** `ErrorCode`에 Spring `HttpStatus` 대신 순수 `int httpStatus`를 사용해 `ArchUnit`의 `domainMustBePureJava` 규칙과 Python 정적 검증기(`validate_code_rules.py`) 양쪽 모두 통과함.

## 3. 구현 및 변경 내역
- **Backend (`backend/`):**
  - `settings.gradle.kts`, `build.gradle.kts` (`testcontainers.version = "1.21.4"`), `gradlew`, `gradle/wrapper/*`, `Dockerfile` (멀티스테이지 Temurin 21, non-root, `-Xms256m -Xmx640m`)
  - 설정: `src/main/resources/{application.yml,application-local.yml}`, `src/test/resources/application-test.yml`
  - 프로덕션 Java 9개 (`@citelens-*` 헤더 + 1:1 문서 카드 `docs/code-map/modules/shared/` + `_FEATURE.md`):
    - `CL-SHR-DOM-001` (`PaperId`), `CL-SHR-DOM-002` (`ErrorCode`), `CL-SHR-DOM-003` (`DomainException`)
    - `CL-SHR-CFG-001` (`CiteLensApplication`), `CL-SHR-CFG-002` (`ClockConfig`), `CL-SHR-CFG-003` (`CiteLensRuntimeProperties`)
    - `CL-SHR-AIN-001` (`GlobalProblemExceptionHandler`), `CL-SHR-AIN-002` (`SystemMetaController`), `CL-SHR-AIN-003` (`SystemMetaResponse`)
  - 테스트 4개: `PaperIdUnitTest.java`, `ArchitectureFitnessTest.java` (**ArchUnit** 7개 규칙), `AbstractIntegrationTest.java` (**Testcontainers** PostgreSQL 16 + Redis 7), `FlywayMigrationIntegrationTest.java`
- **Frontend (`frontend/`):**
  - `package.json`, `package-lock.json`, `tsconfig.json` (`strict: true`, `noUncheckedIndexedAccess: true`), `vite.config.ts`, `vitest.config.ts`, `eslint.config.js` (`@typescript-eslint/no-explicit-any: error`), `index.html`, `src/vite-env.d.ts`
  - 프로덕션 TS/TSX 8개 (`@citelens-*` 헤더 + 1:1 문서 카드):
    - `CL-SHR-MDL-001` (`problemDetail.ts`), `CL-SHR-API-001` (`httpClient.ts`), `CL-SHR-HOK-001` (`useSystemMeta.ts`), `CL-SHR-CMP-001` (`App.tsx`), `CL-SHR-CFG-004` (`main.tsx`)
    - `CL-PPR-MDL-001` (`paperTypes.ts`), `CL-TRE-MDL-001` (`treeTypes.ts`), `CL-LNS-MDL-001` (`lensTypes.ts`)
  - 테스트 1개: `src/shared/api/httpClient.test.ts` (`Vitest`)
- **Benchmarks · Rubric · CI:**
  - `benchmarks/README.md`, `benchmarks/seed/seed-60-papers.json`, `benchmarks/k6/exp01_search.js`, `benchmarks/sql/{exp01_search_explain.sql,exp03_tree_explain.sql}`
  - `docs/benchmarks/golden-20-papers-rubric.md` (`ABSTRACT_ONLY` vs `FULL_TEXT_VERIFIED` 및 `gemini-3.5-flash-lite` vs `gemini-helium` A/B 비교표)
  - `.github/workflows/ci.yml` (`governance`, `backend`, `frontend` 3개 Job)
- **코드 맵 자동 갱신:** `docs/code-map/{INDEX.json,INDEX.md,DEPENDENCY_GRAPH.md}` 및 21개 문서 카드 `AUTO-INDEX`

### 핵심 주의 / 메모
- Zero-Trust 감사(`F-02`)를 통해 `backend/gradle/wrapper/gradle-wrapper.properties`의 `distributionUrl`을 Spring Boot `3.3.6` 공식 호환 라인인 `gradle-8.11.1-bin.zip`으로 고정해 Gradle 10 deprecation 경고를 **0건**으로 제거함.

## 4. Zero-Trust Stage-Gate 감사 결함 및 보완 내역 (`F-01` ~ `F-08`)

| 결함 ID | 발견 내용 | 조치 내용 | 재검증 증거 |
| --- | --- | --- | --- |
| `F-01` | `bootJar` + `-plain.jar` 혼재 가능성 및 `Dockerfile` 와일드카드 복사·`.dockerignore` 누락 | `jar` 태스크 비활성화, `app.jar` 단일 산출물 고정, `backend/.dockerignore` 신설 | `backend/build/libs/` 내 `app.jar` 단일 존재 (`67,680,470 bytes`) |
| `F-02` | `gradle-wrapper.properties`가 `gradle-9.7.1`을 가리켜 deprecation 경고 발생 | `gradle-8.11.1-bin.zip`으로 고정 | `clean bootJar test` **deprecation 경고 0건 (`19s`)** |
| `F-03` | 실DB 쿼리 `EXPLAIN` 파싱, Redis `PING`, `MockMvc` `200`/RFC 7807(`404`/`500` 비밀 비노출) 테스트 부재 | `FlywayMigrationIntegrationTest`(EXPLAIN 2종 + Redis round-trip), `SystemMetaAndErrorIntegrationTest` 신설 | `FlywayMigrationIntegrationTest` **3/3**, `SystemMetaAndErrorIntegrationTest` **3/3** 통과 |
| `F-04` | `ArchUnit`에 `@Data`/`@Setter`, `adapter.out` 역참조, 타 Feature 내부 침범 규칙 누락 | 3개 규칙 추가(총 **10개 규칙**) | `ArchitectureFitnessTest` **10/10 통과** |
| `F-05` | `GET /api/v1/system/meta`가 `docs/api/openapi.yaml`에 미등재 | `System` 태그·경로·`SystemMetaResponse` 스키마 추가 | `openapi.yaml` 검증 (`7 paths, 22 schemas`) |
| `F-06` | `backend/bin/` IDE 산출물 `.gitignore` 누락 | `.gitignore`에 `bin/`, `backend/bin/`, `coverage/`, `*.hprof` 추가 | `git check-ignore` 확인 예정 |
| `F-07` | 프론트엔드 `App.tsx`/`useSystemMeta.ts` 컴포넌트 테스트 부재 | `frontend/src/App.test.tsx` 신설(로딩/성공/오류 상태) | `vitest` **2 files / 4 tests 통과 (`583ms`)** |
| `F-08` | Zero-Trust 단계별 감사 절차가 상시 규칙으로 미명문화 | `.agents/rules/zero-trust-stage-audit.md` 신설, `GEMINI.md`·`SKILL.md` 연동 | 규칙 5개 합계 `24,205 B` (`< 20k` 토큰) |

## 5. 최종 클린 검증 및 수치 (Zero-Trust Re-Verification)
- **실행 환경 / 명령어:**
  ```bash
  # 1) Backend Clean Build + Single BootJar + Full Tests (Java 21, Gradle 8.11.1, Docker 29.10.2)
  JAVA_HOME=/home/choiw/.sdkman/candidates/java/current backend/gradlew -p backend clean bootJar test --no-daemon

  # 2) Frontend (Node v26.15.1)
  npm --prefix frontend run typecheck && npm --prefix frontend run lint && npm --prefix frontend test && npm --prefix frontend run build

  # 3) Governance, Contracts, Security & H2 Scan
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync
  python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --check
  .githooks/pre-commit
  ```
- **최종 검증 결과:**
  | 검증 항목 | 결과 | 소요 시간 / 상세 |
  | --- | --- | --- |
  | `com.citelens.architecture.ArchitectureFitnessTest` (`ArchUnit`) | **10/10 통과 (0 failed)** | `0.494s` |
  | `com.citelens.migration.FlywayMigrationIntegrationTest` (`Testcontainers`) | **3/3 통과 (0 failed)** | `0.543s` (`V1~V4`, `pg_trgm`, `EXPLAIN` 2종, Redis `PONG`) |
  | `com.citelens.shared.adapter.in.web.SystemMetaAndErrorIntegrationTest` | **3/3 통과 (0 failed)** | `0.068s` (`200 OK`, RFC 7807 `404`/`500`, 비밀 비노출) |
  | `com.citelens.shared.domain.PaperIdUnitTest` | **4/4 통과 (0 failed)** | `0.004s` |
  | `backend/build/libs/app.jar` | **단일 JAR 확인** | `67,680,470 bytes` (`-plain.jar` 없음, Gradle 경고 0건) |
  | Frontend `typecheck` / `lint` / `vitest` / `vite build` | **전 항목 통과** | Vitest `2 files / 4 tests` (`583ms`), 번들 `145.93 kB` (`289ms`) |
  | `openapi.yaml` / `ci.yml` / `docker-compose.yml` / 보안·H2 스캔 | **전 항목 통과** | `7 paths / 22 schemas`, H2·시크릿 0건 |
  | `validate_code_rules.py --strict` / `--check` / `pre-commit` | **exit 0 통과** | 프로덕션 파일 `21개`, 등록 컴포넌트 `21개`, 위반 `0건` |

## 6. 다음 작업 (Next Step)
- [ ] `v1.0` 핵심 기능 구현 계획 승인 후 착수: `FR-102`(OpenAlex+arXiv Snowball 적재 & JDBC Batch 멱등 Upsert), `FR-101`(고급 필터/Keyset 검색), `FR-401`(초록 기반 `gemini-helium` 5축 관점 Baseline), 최소 UI
- [ ] `v1.0` 마감 Zero-Trust Stage-Gate Audit 수행 (`EXP-01`, `EXP-06` Baseline `EXPLAIN (ANALYZE, BUFFERS)` 리포트 포함)
