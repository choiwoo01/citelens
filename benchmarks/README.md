# CiteLens 재현 가능한 벤치마크 패키지 (`benchmarks/`)

`docs/benchmarks/EXPERIMENTS_MATRIX.md`의 **`EXP-01`~`EXP-06`**을 동일 데이터셋·동일 컨테이너 리소스 상한에서 재현하기 위한 디렉터리다.

## 디렉터리 구조
- `seed/`: 4개 CS/AI 분야 60편 Snowball 시드 목록 및 적재 스크립트
- `k6/`: `EXP-01`~`EXP-05` 부하 테스트 스크립트
- `sql/`: `EXPLAIN (ANALYZE, BUFFERS)` Before/After 비교 SQL

## 실행 전 필수 확인 (측정 왜곡 방지)
1. **Swap 사용량 0 확인:** `free -h`
2. **Compose 프로필 분리:**
   ```bash
   docker compose --profile app up -d
   # 부하 생성기 실행 시 별도 프로필 사용
   docker compose --profile loadtest run --rm k6 run /scripts/exp01_search.js
   ```
3. 측정 원문은 `docs/benchmarks/YYYY-MM-DD-NN-expXX-주제.md`에 저장한다.
