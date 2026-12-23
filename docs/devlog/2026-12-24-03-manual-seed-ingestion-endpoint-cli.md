# 2026-12-24 (03) — 실제 AI 논문 60편 수동 적재 엔드포인트 · 단발 CLI · 스크립트 추가

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `v2.0` 로컬 실데이터 테스트 편의 확장
- **관련 요구사항:** `FR-102`, `FR-501`, `NFR-03`

---

## 1. 작업 목표
- 기존 `IngestSeedCorpusUseCase` (`CL-ING-PIN-001`)는 내부 구현만 존재해 수동 실행 진입점이 없었다.
- [`seed-60-papers.json`](../../benchmarks/seed/seed-60-papers.json)의 유명 AI 논문 60편을 실제 OpenAlex(+ DBLP/S2/Europe PMC) 파이프라인으로 바로 적재할 수 있도록 REST 엔드포인트, 단발 CLI 러너, 헬퍼 스크립트를 추가한다.

---

## 2. 채팅 Q&A 및 의사결정 로그
- **사용자 요청:** *"실제 seed-60-papers.json의 유명 AI 논문들을 OpenAlex로 바로 적재해 테스트할 수 있는 수동 적재 엔드포인트/커맨드를 추가해"*
- **설계 결정:**
  - `benchmarks/seed/seed-60-papers.json`을 클래스패스(`backend/src/main/resources/data/seed-60-papers.json`)에 번들해 컨테이너/JAR 단독 실행 시에도 경로 의존성 없이 로드한다.
  - 운영(Cloud Run) 보안을 위해 `MANUAL_INGESTION_ENABLED` 토글을 두어 로컬·Compose는 `true`, [`infra/cloudrun/service.yaml`](../../infra/cloudrun/service.yaml)은 `"false"`(비활성 시 RFC 7807 `403 FORBIDDEN`)로 기본 설정한다.
  - HTTP 서버 없이도 포트 충돌 없이 실행 가능한 `--spring.main.web-application-type=none --citelens.cli.ingest-seed=true` 단발 `ApplicationRunner`(`CL-ING-AIN-003`)를 함께 제공한다.

---

## 3. 구현 및 변경 내역
- **도메인·설정·계약:**
  - `backend/src/main/resources/data/seed-60-papers.json` (번들)
  - `ErrorCode.FORBIDDEN(403)` (`CL-SHR-DOM-002`), `CiteLensRuntimeProperties.Ingestion` (`CL-SHR-CFG-003`)
  - `application.yml`, `.env.example`, `docker-compose.yml` (`MANUAL_INGESTION_ENABLED=true`), `infra/cloudrun/service.yaml` (`"false"`)
  - `SeedCatalog` (`CL-ING-DOM-003`), `IngestionConfig.seedCatalog()` (`CL-ING-CFG-001`)
  - `SeedIngestionResponseDto` (`CL-ING-AIN-001`), `SeedIngestionController` (`CL-ING-AIN-002`, `POST /api/v1/admin/ingest/seed`), `SeedIngestionCliRunner` (`CL-ING-AIN-003`)
  - `scripts/ingest-seed.sh` (`chmod +x`), `docs/api/openapi.yaml` (`Ingestion` 태그/경로/스키마/`403`), `README.md` 빠른 시작 갱신
- **테스트:** `SeedIngestionEndpointIntegrationTest` (5개 케이스: 60편 카탈로그 검증, OpenAlex WireMock→DB 저장→`/api/v1/papers` 조회 E2E, 미존재 도메인 `400` RFC 7807, 토글 비활성 `403`, CLI 러너 실행 검증)

---

## 4. 검증 및 수치
- **거버넌스 · 환경변수:** `validate_code_rules.py --strict` · `index_codebase.py --check` (**`170/170` 컴포넌트**, 드리프트 `0건`), `.env.example` 누락 **`0건`**, `bash -n scripts/ingest-seed.sh` 통과
- **Backend 클린 빌드 + 전체 테스트:** `clean bootJar test --no-daemon` **`BUILD SUCCESSFUL` (`37s`)**, **`80/80` 통과** (`ArchUnit` `10/10`, 경고 `0건`, 단일 `app.jar`)

---

## 5. 다음 작업 (Next Step)
- [ ] 로컬에서 `docker compose --profile app up -d --build` 후 `./scripts/ingest-seed.sh --domains llm_rag_agent --limit 10 --hops 0` 실행으로 실제 OpenAlex 적재 및 `http://localhost:5173` UI 체험
