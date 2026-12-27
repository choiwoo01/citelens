# [YYYY-MM-DD-NN] 적대적 차분 감사 리포트: `<감사 주제>`

- **감사 일시:** YYYY-MM-DD HH:MM+09:00
- **기준 커밋 (`last_audited_commit`):** `<BASE_SHA>`
- **대상 커밋 (`HEAD`):** `<HEAD_SHA>`
- **발동 사유:** `<prod_commits / prod_files / prod_lines / high_risk_files / stage-gate>`
- **검토 원칙:** 전면 불신 (`Assume-Broken / Guilty-Until-Proven-Innocent`) — 모든 변동 파일 100% 대상

---

## 1. 감사 범위 (100% Diff Coverage)

| 구분 | 파일 수 | 변경 줄 수 (`+add/-del`) | 비고 |
| --- | ---: | ---: | --- |
| High-Risk | `0` | `+0/-0` | |
| Production | `0` | `+0/-0` | |
| Tests | `0` | `+0/-0` | |
| Docs / Config | `0` | `+0/-0` | |

- `audit_tracker.py scope` 대상 파일 누락: **0건**

## 2. 전면 불신 공격 매트릭스 (Assume-Broken Proof Matrix)

| 대상 파일 | 위험 등급 | 가정한 결함 (공격 시나리오 / 축) | 검증 방법 | 실실행 증거 | 판정 |
| --- | --- | --- | --- | --- | --- |
| `path/to/file` | `HIGH` / `MED` / `LOW` | 축 N: 어떻게 깨지는가 | 정적/단위/통합/자체 회귀 | 정확한 출력·로그 요약 | `PASS` / `FIXED` |

## 3. 발견 결함 및 수정 재검증 (Findings & Re-verification)

- **발견 결함 수 / 수정 완료 수 / 미해결 수:** `0 / 0 / 0`

| ID | 대상 파일 | 심각도 | 결함 내용 | 수정 조치 | 재검증 증거 |
| --- | --- | --- | --- | --- | --- |
| — | 없음 | — | — | — | — |

## 4. 독립 실행 증거 (Independent Execution Evidence)

```text
# 실제 실행한 명령어와 핵심 출력 발췌 (시크릿 제외)
```

## 5. 최종 판정

- **미해결 결함:** `0건`
- **결론:** `APPROVED` (모든 변동 파일이 반증 공격 및 독립 실행 증거를 통과함)
