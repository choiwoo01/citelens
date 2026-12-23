# CiteLens 의존성 그래프 (`DEPENDENCY_GRAPH.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. Feature 간 의존성 그래프

```mermaid
flowchart LR
    F_analysisjob["analysisjob"]
    F_dependencytree["dependencytree"]
    F_lens["lens"]
    F_paper["paper"]
    F_analysisjob --> F_paper
    F_dependencytree --> F_paper
    F_lens --> F_paper
```

## 2. 컴포넌트 의존성 및 크로스스택 그래프

```mermaid
flowchart LR
    CL_JOB_SQL_001["CL-JOB-SQL-001 (analysisjob/migration)"]
    CL_LNS_SQL_001["CL-LNS-SQL-001 (lens/migration)"]
    CL_PPR_SQL_001["CL-PPR-SQL-001 (paper/migration)"]
    CL_TRE_SQL_001["CL-TRE-SQL-001 (dependencytree/migration)"]
    CL_JOB_SQL_001 --> CL_PPR_SQL_001
    CL_LNS_SQL_001 --> CL_PPR_SQL_001
    CL_TRE_SQL_001 --> CL_PPR_SQL_001
```

## 3. 고영향도(High Fan-In) 핵심 모듈 및 폭발 반경

| Component ID | Feature / Layer | 직속 역참조 (`used_by`) | 크로스스택 링크 | 연관 테스트 |
| --- | --- | --- | --- | --- |
| `CL-PPR-SQL-001` | `paper/migration` | `3` | `0` | `0` |
| `CL-JOB-SQL-001` | `analysisjob/migration` | `0` | `0` | `0` |
| `CL-LNS-SQL-001` | `lens/migration` | `0` | `0` | `0` |
| `CL-TRE-SQL-001` | `dependencytree/migration` | `0` | `0` | `0` |
