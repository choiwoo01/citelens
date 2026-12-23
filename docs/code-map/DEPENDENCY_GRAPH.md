# CiteLens 의존성 그래프 (`DEPENDENCY_GRAPH.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. Feature 간 의존성 그래프

```mermaid
flowchart LR
    F_analysisjob["analysisjob"]
    F_dependencytree["dependencytree"]
    F_lens["lens"]
    F_paper["paper"]
    F_shared["shared"]
    F_analysisjob --> F_paper
    F_dependencytree --> F_paper
    F_lens --> F_paper
```

## 2. 컴포넌트 의존성 및 크로스스택 그래프

```mermaid
flowchart LR
    CL_JOB_SQL_001["CL-JOB-SQL-001 (analysisjob/migration)"]
    CL_LNS_MDL_001["CL-LNS-MDL-001 (lens/model)"]
    CL_LNS_SQL_001["CL-LNS-SQL-001 (lens/migration)"]
    CL_PPR_MDL_001["CL-PPR-MDL-001 (paper/model)"]
    CL_PPR_SQL_001["CL-PPR-SQL-001 (paper/migration)"]
    CL_SHR_AIN_001["CL-SHR-AIN-001 (shared/adapter-in)"]
    CL_SHR_AIN_002["CL-SHR-AIN-002 (shared/adapter-in)"]
    CL_SHR_AIN_003["CL-SHR-AIN-003 (shared/adapter-in)"]
    CL_SHR_API_001["CL-SHR-API-001 (shared/api)"]
    CL_SHR_CFG_001["CL-SHR-CFG-001 (shared/config)"]
    CL_SHR_CFG_002["CL-SHR-CFG-002 (shared/config)"]
    CL_SHR_CFG_003["CL-SHR-CFG-003 (shared/config)"]
    CL_SHR_CFG_004["CL-SHR-CFG-004 (shared/config)"]
    CL_SHR_CMP_001["CL-SHR-CMP-001 (shared/components)"]
    CL_SHR_DOM_001["CL-SHR-DOM-001 (shared/domain)"]
    CL_SHR_DOM_002["CL-SHR-DOM-002 (shared/domain)"]
    CL_SHR_DOM_003["CL-SHR-DOM-003 (shared/domain)"]
    CL_SHR_HOK_001["CL-SHR-HOK-001 (shared/hooks)"]
    CL_SHR_MDL_001["CL-SHR-MDL-001 (shared/model)"]
    CL_TRE_MDL_001["CL-TRE-MDL-001 (dependencytree/model)"]
    CL_TRE_SQL_001["CL-TRE-SQL-001 (dependencytree/migration)"]
    CL_JOB_SQL_001 --> CL_PPR_SQL_001
    CL_LNS_SQL_001 --> CL_PPR_SQL_001
    CL_SHR_AIN_001 --> CL_SHR_DOM_002
    CL_SHR_AIN_001 --> CL_SHR_DOM_003
    CL_SHR_AIN_002 --> CL_SHR_AIN_003
    CL_SHR_AIN_002 -.->|"endpoint"| CL_SHR_API_001
    CL_SHR_AIN_002 --> CL_SHR_CFG_003
    CL_SHR_API_001 --> CL_SHR_MDL_001
    CL_SHR_CFG_004 --> CL_SHR_CMP_001
    CL_SHR_CMP_001 --> CL_SHR_HOK_001
    CL_SHR_DOM_003 --> CL_SHR_DOM_002
    CL_SHR_HOK_001 --> CL_SHR_API_001
    CL_SHR_HOK_001 --> CL_SHR_MDL_001
    CL_TRE_MDL_001 --> CL_PPR_MDL_001
    CL_TRE_SQL_001 --> CL_PPR_SQL_001
```

## 3. 고영향도(High Fan-In) 핵심 모듈 및 폭발 반경

| Component ID | Feature / Layer | 직속 역참조 (`used_by`) | 크로스스택 링크 | 연관 테스트 |
| --- | --- | --- | --- | --- |
| `CL-PPR-SQL-001` | `paper/migration` | `3` | `0` | `0` |
| `CL-SHR-DOM-002` | `shared/domain` | `2` | `0` | `2` |
| `CL-SHR-MDL-001` | `shared/model` | `2` | `0` | `0` |
| `CL-SHR-API-001` | `shared/api` | `1` | `1` | `1` |
| `CL-PPR-MDL-001` | `paper/model` | `1` | `0` | `0` |
| `CL-SHR-AIN-003` | `shared/adapter-in` | `1` | `0` | `1` |
| `CL-SHR-CFG-003` | `shared/config` | `1` | `0` | `1` |
| `CL-SHR-CMP-001` | `shared/components` | `1` | `0` | `1` |
| `CL-SHR-DOM-003` | `shared/domain` | `1` | `0` | `2` |
| `CL-SHR-HOK-001` | `shared/hooks` | `1` | `0` | `0` |
| `CL-SHR-AIN-002` | `shared/adapter-in` | `0` | `1` | `1` |
| `CL-JOB-SQL-001` | `analysisjob/migration` | `0` | `0` | `0` |
| `CL-LNS-MDL-001` | `lens/model` | `0` | `0` | `0` |
| `CL-LNS-SQL-001` | `lens/migration` | `0` | `0` | `0` |
| `CL-SHR-AIN-001` | `shared/adapter-in` | `0` | `0` | `0` |
