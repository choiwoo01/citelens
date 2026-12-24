# ADR-017: \$0/월 FinOps 클라우드 중립 배포 전략 (AWS Free Plan · 무카드 \$0 · 로컬 배포 준비 모드)

- **상태:** `Accepted` (`2026-12-24`, `v2.1 → v3.0`)
- **관련 요구사항:** `NFR-03`, `NFR-06`, `NFR-08`, `NFR-09`
- **보완 대상:** [`infra/cloudrun/README.md`](../../infra/cloudrun/README.md), [`ADR-009`](009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md)

---

## 1. 배경 (Context)
- 기존 [`infra/cloudrun/`](../../infra/cloudrun/README.md) 설계는 **Cloud SQL(PostgreSQL 16) + Memorystore Redis** 상시 구동 기준이어서 유휴 상태에서도 월 **\$35~90+** 과금이 발생하며, 2초 주기 Outbox 폴러(`ANALYSIS_JOB_POLLER_ENABLED=true`)가 Scale-to-Zero 절전을 깨뜨린다.
- 50만 편 벤치마크 DB(`~4 GB` + 인덱스 `~1.8 GB`)를 클라우드에 올리면 유료 스토리지가 필수지만, 무료 티어 데모 코퍼스는 **핵심 검증 논문 3,000~5,000편 + `halfvec(768)` (`~150~250 MB`)**만으로 충분하다.
- 커리어 관점에서 기존 졸업작품(`Capstone_AI_MoodSnapper`)은 **GCP Cloud Run** 경험을 이미 증명했고 국내 IT·금융·대기업 백엔드 공고 표준은 **AWS**이므로, CiteLens는 **GCP + AWS 이중 클라우드 역량**을 갖추되 **초과 과금 위험 \$0**를 최우선 제약으로 설계한다.

## 2. 검토한 대안 (Options Considered)

| 구분 | 구성 | 월 비용 / 카드 필요 여부 | 초과 과금 위험 및 주요 제약 | 판정 |
| --- | --- | --- | --- | --- |
| **대안 A** | GCP Cloud SQL + Memorystore + Cloud Run | 월 \$35~90+ / 카드 필수 | 상시 고정비 발생 (`asia-northeast3` Tier 2 단가 +20~40%) | **기각** |
| **대안 B-1** *(데이터·정적 영구 \$0)* | **Cloudflare Pages** (무제한 대역폭, 월 500 빌드) + **Neon Postgres Free** (`1 GB`, `pgvector`/`halfvec`, 월 100 CU-시간 ≈ 400시간 활성, 5분 자동 Scale-to-Zero, 7일 정지 없음) + **Upstash Redis Free** (월 50만 커맨드, `256 MB`, Lua `EVAL` + Streams + `rediss://`) | **\$0 / 무카드** | 유휴 시 0원; Supabase의 7일 비활성 정지 함정 없음 | **채택 (공통 데이터·정적 계층)** |
| **대안 B-2a** *(AWS Free Plan 컴퓨트)* | **AWS Free Plan** (2025년 7월 이후 신규 가입 **\$100 + 온보딩 태스크 \$100 = 6개월 \$200 크레딧**) + ECR + **ECS Fargate / ECS Express Mode** 또는 EC2 ARM(`t4g.small`) + Terraform IaC | **\$0 / Free Plan 자동 차단** | 크레딧·6개월 소진 시 서비스 자동 제한(예상 외 청구 차단). **함정 주의:** App Runner 신규 가입 중단(`2026-04-30`), NAT Gateway(~\$32.85/월) 미사용(퍼블릭 서브넷 + 엄격한 SG), RDS `gp3` 과금 함정 회피(DB는 Neon 사용) | **채택 (1순위 학습·포트폴리오 옵션)** |
| **대안 B-2b** *(무카드 영구 \$0 컴퓨트)* | **Azure for Students**(대학 이메일 무카드 \$100/12개월 + Container Apps Always Free: 18만 vCPU-s, 36만 GiB-s, 200만 요청, `minReplicas=0`, 한도 소진 시 자동 정지) 또는 **Koyeb Free**(`512 MB`, 1시간 슬립, 1~5초 콜드스타트) / **Render Free**(`512 MB`, 15분 슬립) | **\$0 / 무카드** | `512 MB` 제약 시 `-Xmx280m` + AppCDS JVM 경량 튜닝 필요 | **채택 (영구 상시 URL 대안)** |
| **대안 B-2c** *(GCP Always Free)* | **Cloud Run `asia-east1` (대만 Tier 1)** (`minScale: 0`, `maxScale: 2`, 월 18만 vCPU-s, 36만 GiB-s, 200만 요청) | **\$0 / 카드 필요** | GCP는 하드 과금 차단 스위치 없음 → `maxScale: 2`, `API4` IP Rate Limit, **\$1 예산 알람** 필수 | **선택 옵션** |
| **대안 B-2d** *(Oracle ARM)* | OCI Always Free Ampere A1 (신규 무료 계정 **2 OCPU / 12 GB RAM**) | **\$0 / 본인인증 카드 필요** | 춘천 ARM 미지원 및 서울/도쿄 `Out of host capacity` 품절 극심 | **보류** |
| **대안 B-2e** *(배포 준비 + 로컬 검증)* | **Terraform IaC(`validate`/`plan`) + `application-prod-free.yml` + 로컬 Docker `512m`/`1g` 검증 + Playwright E2E** *(면접 10분 시연 시 `cloudflared` 임시 HTTPS 터널)* | **\$0 / 클라우드 계정 불필요** | 상시 공개 URL 없음; 단, 비용 0원으로 모든 성능·보안·IaC 증거 확보 | **기본 안전선 보장** |

## 3. 결정 사항 — Week 2~8에 선행 반영하는 4가지 \$0 FinOps 설계
1. **로컬 50만 편 벤치마크 vs 클라우드 데모 이중화 (`Week 2`):**
   - 로컬 `citelens_scale`은 50만 편으로 `EXP-08`~`EXP-11` 전량을 실측하고, `scripts/etl/export_demo_subset.sh`로 검증된 핵심 논문 **3,000~5,000편 + `halfvec(768)`(`~150~250 MB`)**를 분리 패킹해 Neon 1 GB 무료 티어에 적재 가능하게 유지한다.
2. **Serverless Scale-to-Zero 호환 `on-demand` Outbox 모드 (`Week 5`~`Week 7`):**
   - `citelens.jobs.dispatch-mode=poll | on-demand` 분기를 추가한다. `prod-free` 프로필에서는 2초 주기 백그라운드 폴러를 비활성화하고 요청 시점에만 비동기 실행해 유휴 시 Neon(5분 후 절전)·Upstash(0 커맨드)·컨테이너(Scale-to-Zero) 모두 **0원 유지**를 달성한다.
3. **클라우드 중립 TLS 프로필 (`Week 6`):**
   - `application-prod-free.yml`에서 `SPRING_DATA_REDIS_URL` (`rediss://`), JDBC `sslmode=require`, `HikariCP minimum-idle=0`, `API4` IP Rate Limit, `API5` Admin RBAC를 지원해 AWS/Azure/Koyeb/GCP 어디든 이미지 변경 없이 이식한다.
4. **AWS Terraform IaC + `512 MB` 초경량 JVM 컨테이너 (`Week 7`~`Week 8`):**
   - `infra/aws-terraform/` (VPC, 퍼블릭 서브넷 SG — NAT Gateway 제외, IAM OIDC, ECR, ECS Express/Fargate 또는 EC2 ARM)와 경량 JRE + AppCDS(`-Xmx280m -XX:MaxMetaspaceSize=128m`) Dockerfile 프로필을 추가해 로컬 Docker `mem_limit: 512m`·`1g`에서 정량 검증한다.

## 4. 전환 임계점 (Re-evaluation Triggers)
- 공개 데모 MAU가 **1,000명**을 초과하거나, Neon 스토리지가 **1 GB**에 근접하거나, Upstash 월 커맨드가 **500,000건**을 초과할 경우 유료 티어 전환 또는 자체 VPS 이관을 검토한다.
- AWS Free Plan(`6개월 / \$200`) 만료 전 계속 운영이 필요하면 데이터·정적 계층(Neon + Upstash + Cloudflare Pages)을 유지한 채 **Azure for Students / Koyeb 무카드 \$0** 또는 **로컬 배포 준비 모드**로 무중단 이전한다.
