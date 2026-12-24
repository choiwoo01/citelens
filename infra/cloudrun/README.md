# CiteLens Cloud Run 배포 가이드 (`infra/cloudrun/`)

> [!NOTE]
> **비용 경고 (`ADR-017` 참조):** 본 문서의 **Cloud SQL + Memorystore Redis** 구성은 유휴 상태에서도 월 **\$35~90+** 고정비가 발생하며, `asia-northeast3`(서울)은 **Tier 2** 리전입니다(단가 +20~40%).
> 예산 **\$0/월** 환경에서는 [`docs/adr/017-zero-cost-finops-cloud-neutral-deployment.md`](../../docs/adr/017-zero-cost-finops-cloud-neutral-deployment.md)의 **클라우드 중립 FinOps 전략**(Cloudflare Pages + Neon `1 GB` + Upstash Redis + `on-demand` Outbox + AWS Free Plan / Azure Students·Koyeb 무카드 / Cloud Run `asia-east1` Tier 1 중 택1)을 우선 적용하세요.

이 디렉터리는 **`EXP-04` 실측 리소스 상한(`cpu: 2`, `memory: 1Gi`, `-Xmx640m`, `containerConcurrency: 40`, `HikariCP=10`, Virtual Threads)**을 반영한 Google Cloud Run Knative Service 매니페스트를 제공합니다.

> **보안 원칙:** `service.yaml`에는 평문 시크릿을 절대 기재하지 않으며, 모든 API 키·DB 비밀번호는 **Secret Manager (`secretKeyRef`)**로만 주입합니다.

---

## 1. 사전 준비 (Artifact Registry · Secret Manager)

```bash
export PROJECT_ID=<YOUR_GCP_PROJECT_ID>
export REGION=asia-northeast3

# 1) Artifact Registry 저장소 생성 (최초 1회)
gcloud artifacts repositories create citelens \
  --repository-format=docker \
  --location="${REGION}" \
  --project="${PROJECT_ID}"

# 2) 컨테이너 이미지 빌드 & 푸시 (단일 app.jar, non-root user citelens)
gcloud builds submit ./backend \
  --tag="${REGION}-docker.pkg.dev/${PROJECT_ID}/citelens/citelens-api:v2.0.0" \
  --project="${PROJECT_ID}"

# 3) Secret Manager 시크릿 등록 (평문 값은 로컬 stdin으로만 전달)
for name in citelens-db-password citelens-gemini-api-key citelens-openalex-api-key citelens-s2-api-key; do
  gcloud secrets create "${name}" --replication-policy="automatic" --project="${PROJECT_ID}" || true
done
```

## 2. Cloud SQL (`pgvector` 확장) & Memorystore Redis
- **Cloud SQL PostgreSQL 16:** `CREATE EXTENSION IF NOT EXISTS vector;` 및 `pg_trgm` 지원. Flyway `V1`~`V6`가 기동 시 자동 적용됩니다.
- **Memorystore Redis 7:** Serverless VPC Access 또는 Direct VPC egress를 통해 `REDIS_HOST`로 연결합니다.
- **GROBID Sidecar:** 기본 `GROBID_ENABLED=false` (메모리 절감). PDF 본문 파싱이 필요할 때만 별도 Cloud Run 서비스(2 GiB RAM)로 분리 배포하고 `GROBID_BASE_URL`을 주입합니다.

## 3. Cloud Run 배포

`infra/cloudrun/service.yaml`의 `<PROJECT_ID>`, `<REGION>`, `<CLOUD_SQL_INSTANCE>`, `<MEMORYSTORE_REDIS_IP>`, `<DB_NAME>`, 이메일 플레이스홀더를 실제 값으로 치환한 뒤 실행합니다.

```bash
gcloud run services replace infra/cloudrun/service.yaml \
  --region="${REGION}" \
  --project="${PROJECT_ID}"
```

## 4. 사이징 근거 (`ADR-009`, `EXP-04`)
- `cpu: 2 / memory: 1Gi / -Xms256m -Xmx640m`: JVM 힙 640 MiB + 메타스페이스/네이티브/스레드 384 MiB 여유로 OOM Killer 방지.
- `minScale: 0` vs `1`: 유휴 비용 절감 시 `minScale: 0` + `startup-cpu-boost: true`, 데모/피크 트래픽에서 콜드스타트 0초가 필요할 때 `minScale: 1`로 전환.
- `containerConcurrency: 40` + `HIKARI_MAX_POOL_SIZE: 10` + `SPRING_THREADS_VIRTUAL_ENABLED: true`: I/O 대기 요청은 가상 스레드와 Redis 캐시가 흡수하고 DB 커넥션 풀 경합을 최소화.
