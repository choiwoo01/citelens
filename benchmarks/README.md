# CiteLens 재현 가능한 벤치마크 패키지 (`benchmarks/`)

`docs/benchmarks/EXPERIMENTS_MATRIX.md`의 **`EXP-01`~`EXP-07`**을 동일 데이터셋·동일 컨테이너 리소스 상한에서 재현하기 위한 디렉터리다.

## 디렉터리 구조
- `seed/`: 60편 Snowball 시드 목록(`seed-60-papers.json`) 및 10,000편 벤치마크 SQL 시드(`load_benchmark_seed.sql`)
- `k6/`: `exp01_search.js`, `exp02_dryrun.js`, `exp03_tree.js`, `exp04_concurrency_rampup.js`
- `sql/`: `exp01_search_explain.sql`, `exp03_tree_explain.sql`, `exp07_hybrid_explain.sql`

## 실행 전 필수 확인 (측정 왜곡 방지)
1. **Swap 사용량 0 확인:** `free -h`
2. **Compose 프로필 분리 구동 & 시드 적재:**
   ```bash
   docker compose --profile app up -d --build
   docker exec -i citelens-postgres psql -U citelens -d citelens < benchmarks/seed/load_benchmark_seed.sql
   # 부하 생성기 실행 시 별도 loadtest 프로필 사용 (네트워크 공유)
   docker compose --profile loadtest run --rm -e BASE_URL=http://api:8080 k6 run /scripts/exp04_concurrency_rampup.js
   ```
3. **종료 및 정리:** `docker compose --profile app down -v`
4. 측정 원문은 `docs/benchmarks/YYYY-MM-DD-NN-expXX-주제.md`에 저장한다.
