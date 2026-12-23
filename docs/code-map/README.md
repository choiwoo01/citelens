# CiteLens 코드 맵 & 양방향 의존성 인덱스 (`docs/code-map/`)

AI 에이전트가 **전역 grep 대신 기계적으로 코드를 탐색하고, 수정 전 영향 범위(Blast Radius)를 정확히 파악**하며, **연관된 코드들이 서로의 문서를 상대 링크로 참조**하도록 유지하는 중앙 코드 지도다.

## 1. 파일 구성

| 파일 / 폴더 | 역할 | 관리 방식 |
| --- | --- | --- |
| `INDEX.json` | 전체 컴포넌트 노드·정방향/역방향 엣지·크로스스택(REST/DB) 링크·`FR/NFR` 역인덱스·SHA-256 해시 | 자동 생성 (`index_codebase.py --sync`) |
| `INDEX.md` | Feature/Layer별 컴포넌트 카탈로그 및 `FR-101`~`NFR-07` 추적 매트릭스 | 자동 생성 (`index_codebase.py --sync`) |
| `DEPENDENCY_GRAPH.md` | Mermaid 의존성 다이어그램 + 고영향도(High Fan-In) 핵심 모듈 표 | 자동 생성 (`index_codebase.py --sync`) |
| `modules/<feature>/_FEATURE.md` | Bounded Context별 목적·허용 계약·소유 테이블/엔드포인트 문서 | 에이전트/개발자 작성 |
| `modules/<feature>/<ID>.md` | 개별 컴포넌트 코드 문서 카드 (책임·불변식·OOP 패턴 근거·주의사항 + `AUTO-INDEX` 양방향 링크) | 본문 수동 + `AUTO-INDEX` 자동 주입 |

## 2. 컴포넌트 ID 규격

`CL-<FEAT>-<LAYER>-<NNN>`
- **FEAT:** `SHR`(shared), `PPR`(paper), `FLT`(filterassist), `TRE`(dependencytree), `LNS`(lens), `ING`(ingestion), `JOB`(analysisjob)
- **LAYER (Backend):** `DOM`, `PIN`, `POU`, `APP`, `AIN`, `AOU`, `CFG`
- **LAYER (Frontend):** `MDL`, `API`, `HOK`, `CMP`, `CFG`
- **LAYER (SQL):** `SQL`

## 3. 에이전트 필수 CLI 명령어

```bash
# 1) 요구사항으로 구현 컴포넌트 조회
python3 .agents/skills/agent-coding-workflow/scripts/query_index.py --req FR-301

# 2) Feature 전체 컴포넌트 계층별 조회
python3 .agents/skills/agent-coding-workflow/scripts/query_index.py --feature dependencytree

# 3) 수정 대상(ID 또는 파일 경로)의 전이 영향 범위·연관 문서·테스트 조회
python3 .agents/skills/agent-coding-workflow/scripts/query_index.py --impact CL-TRE-DOM-001

# 4) 코드 문서 카드 AUTO-INDEX + INDEX.json/INDEX.md/DEPENDENCY_GRAPH.md + WORK_DASHBOARD.md 동기화
python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync

# 5) OOP·계층·크기·헤더·문서·의존성 선언·인덱스 드리프트 엄격 검증
python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
```
