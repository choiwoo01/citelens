# CiteLens 의존성 그래프 (`DEPENDENCY_GRAPH.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. Feature 간 의존성 그래프

```mermaid
flowchart LR
    F_analysisjob["analysisjob"]
    F_dependencytree["dependencytree"]
    F_ingestion["ingestion"]
    F_lens["lens"]
    F_paper["paper"]
    F_shared["shared"]
    F_analysisjob --> F_lens
    F_analysisjob --> F_paper
    F_dependencytree --> F_paper
    F_dependencytree --> F_shared
    F_ingestion --> F_dependencytree
    F_ingestion --> F_lens
    F_ingestion --> F_paper
    F_ingestion --> F_shared
    F_lens --> F_dependencytree
    F_lens --> F_paper
    F_lens --> F_shared
    F_paper --> F_dependencytree
    F_paper --> F_shared
    F_shared --> F_lens
    F_shared --> F_paper
```

## 2. 컴포넌트 의존성 및 크로스스택 그래프

```mermaid
flowchart LR
    CL_ING_AOU_001["CL-ING-AOU-001 (ingestion/adapter-out)"]
    CL_ING_AOU_002["CL-ING-AOU-002 (ingestion/adapter-out)"]
    CL_ING_AOU_003["CL-ING-AOU-003 (ingestion/adapter-out)"]
    CL_ING_AOU_004["CL-ING-AOU-004 (ingestion/adapter-out)"]
    CL_ING_AOU_005["CL-ING-AOU-005 (ingestion/adapter-out)"]
    CL_ING_AOU_006["CL-ING-AOU-006 (ingestion/adapter-out)"]
    CL_ING_AOU_007["CL-ING-AOU-007 (ingestion/adapter-out)"]
    CL_ING_AOU_008["CL-ING-AOU-008 (ingestion/adapter-out)"]
    CL_ING_AOU_009["CL-ING-AOU-009 (ingestion/adapter-out)"]
    CL_ING_APP_001["CL-ING-APP-001 (ingestion/application)"]
    CL_ING_CFG_001["CL-ING-CFG-001 (ingestion/config)"]
    CL_ING_DOM_001["CL-ING-DOM-001 (ingestion/domain)"]
    CL_ING_DOM_002["CL-ING-DOM-002 (ingestion/domain)"]
    CL_ING_PIN_001["CL-ING-PIN-001 (ingestion/port-in)"]
    CL_ING_POU_001["CL-ING-POU-001 (ingestion/port-out)"]
    CL_ING_POU_002["CL-ING-POU-002 (ingestion/port-out)"]
    CL_ING_POU_003["CL-ING-POU-003 (ingestion/port-out)"]
    CL_ING_POU_004["CL-ING-POU-004 (ingestion/port-out)"]
    CL_JOB_SQL_001["CL-JOB-SQL-001 (analysisjob/migration)"]
    CL_LNS_AIN_001["CL-LNS-AIN-001 (lens/adapter-in)"]
    CL_LNS_AIN_002["CL-LNS-AIN-002 (lens/adapter-in)"]
    CL_LNS_AIN_003["CL-LNS-AIN-003 (lens/adapter-in)"]
    CL_LNS_AOU_001["CL-LNS-AOU-001 (lens/adapter-out)"]
    CL_LNS_AOU_002["CL-LNS-AOU-002 (lens/adapter-out)"]
    CL_LNS_API_001["CL-LNS-API-001 (lens/api)"]
    CL_LNS_APP_001["CL-LNS-APP-001 (lens/application)"]
    CL_LNS_APP_002["CL-LNS-APP-002 (lens/application)"]
    CL_LNS_CMP_001["CL-LNS-CMP-001 (lens/components)"]
    CL_LNS_DOM_001["CL-LNS-DOM-001 (lens/domain)"]
    CL_LNS_DOM_002["CL-LNS-DOM-002 (lens/domain)"]
    CL_LNS_DOM_003["CL-LNS-DOM-003 (lens/domain)"]
    CL_LNS_DOM_004["CL-LNS-DOM-004 (lens/domain)"]
    CL_LNS_DOM_005["CL-LNS-DOM-005 (lens/domain)"]
    CL_LNS_HOK_001["CL-LNS-HOK-001 (lens/hooks)"]
    CL_LNS_MDL_001["CL-LNS-MDL-001 (lens/model)"]
    CL_LNS_PIN_001["CL-LNS-PIN-001 (lens/port-in)"]
    CL_LNS_PIN_002["CL-LNS-PIN-002 (lens/port-in)"]
    CL_LNS_POU_001["CL-LNS-POU-001 (lens/port-out)"]
    CL_LNS_POU_002["CL-LNS-POU-002 (lens/port-out)"]
    CL_LNS_POU_003["CL-LNS-POU-003 (lens/port-out)"]
    CL_LNS_SQL_001["CL-LNS-SQL-001 (lens/migration)"]
    CL_PPR_AIN_001["CL-PPR-AIN-001 (paper/adapter-in)"]
    CL_PPR_AIN_002["CL-PPR-AIN-002 (paper/adapter-in)"]
    CL_PPR_AOU_001["CL-PPR-AOU-001 (paper/adapter-out)"]
    CL_PPR_API_001["CL-PPR-API-001 (paper/api)"]
    CL_PPR_APP_001["CL-PPR-APP-001 (paper/application)"]
    CL_PPR_CFG_001["CL-PPR-CFG-001 (paper/config)"]
    CL_PPR_CMP_001["CL-PPR-CMP-001 (paper/components)"]
    CL_PPR_DOM_001["CL-PPR-DOM-001 (paper/domain)"]
    CL_PPR_DOM_002["CL-PPR-DOM-002 (paper/domain)"]
    CL_PPR_DOM_003["CL-PPR-DOM-003 (paper/domain)"]
    CL_PPR_DOM_004["CL-PPR-DOM-004 (paper/domain)"]
    CL_PPR_DOM_005["CL-PPR-DOM-005 (paper/domain)"]
    CL_PPR_DOM_006["CL-PPR-DOM-006 (paper/domain)"]
    CL_PPR_DOM_007["CL-PPR-DOM-007 (paper/domain)"]
    CL_PPR_DOM_008["CL-PPR-DOM-008 (paper/domain)"]
    CL_PPR_DOM_009["CL-PPR-DOM-009 (paper/domain)"]
    CL_PPR_DOM_010["CL-PPR-DOM-010 (paper/domain)"]
    CL_PPR_DOM_011["CL-PPR-DOM-011 (paper/domain)"]
    CL_PPR_DOM_012["CL-PPR-DOM-012 (paper/domain)"]
    CL_PPR_DOM_013["CL-PPR-DOM-013 (paper/domain)"]
    CL_PPR_DOM_014["CL-PPR-DOM-014 (paper/domain)"]
    CL_PPR_DOM_015["CL-PPR-DOM-015 (paper/domain)"]
    CL_PPR_DOM_016["CL-PPR-DOM-016 (paper/domain)"]
    CL_PPR_DOM_017["CL-PPR-DOM-017 (paper/domain)"]
    CL_PPR_HOK_001["CL-PPR-HOK-001 (paper/hooks)"]
    CL_PPR_MDL_001["CL-PPR-MDL-001 (paper/model)"]
    CL_PPR_PIN_001["CL-PPR-PIN-001 (paper/port-in)"]
    CL_PPR_POU_001["CL-PPR-POU-001 (paper/port-out)"]
    CL_PPR_SQL_001["CL-PPR-SQL-001 (paper/migration)"]
    CL_PPR_SQL_002["CL-PPR-SQL-002 (paper/migration)"]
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
    CL_TRE_AIN_001["CL-TRE-AIN-001 (dependencytree/adapter-in)"]
    CL_TRE_AIN_002["CL-TRE-AIN-002 (dependencytree/adapter-in)"]
    CL_TRE_AOU_001["CL-TRE-AOU-001 (dependencytree/adapter-out)"]
    CL_TRE_AOU_002["CL-TRE-AOU-002 (dependencytree/adapter-out)"]
    CL_TRE_APP_001["CL-TRE-APP-001 (dependencytree/application)"]
    CL_TRE_CFG_001["CL-TRE-CFG-001 (dependencytree/config)"]
    CL_TRE_DOM_001["CL-TRE-DOM-001 (dependencytree/domain)"]
    CL_TRE_DOM_002["CL-TRE-DOM-002 (dependencytree/domain)"]
    CL_TRE_DOM_003["CL-TRE-DOM-003 (dependencytree/domain)"]
    CL_TRE_DOM_004["CL-TRE-DOM-004 (dependencytree/domain)"]
    CL_TRE_DOM_005["CL-TRE-DOM-005 (dependencytree/domain)"]
    CL_TRE_MDL_001["CL-TRE-MDL-001 (dependencytree/model)"]
    CL_TRE_PIN_001["CL-TRE-PIN-001 (dependencytree/port-in)"]
    CL_TRE_POU_001["CL-TRE-POU-001 (dependencytree/port-out)"]
    CL_TRE_POU_002["CL-TRE-POU-002 (dependencytree/port-out)"]
    CL_TRE_SQL_001["CL-TRE-SQL-001 (dependencytree/migration)"]
    CL_ING_AOU_001 --> CL_ING_AOU_005
    CL_ING_AOU_001 --> CL_ING_POU_002
    CL_ING_AOU_001 -.->|"table"| CL_LNS_AOU_001
    CL_ING_AOU_001 -.->|"table"| CL_PPR_AOU_001
    CL_ING_AOU_001 --> CL_PPR_DOM_003
    CL_ING_AOU_001 --> CL_PPR_DOM_011
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_ING_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_ING_AOU_001 -.->|"table"| CL_TRE_SQL_001
    CL_ING_AOU_002 --> CL_ING_AOU_004
    CL_ING_AOU_002 --> CL_ING_DOM_002
    CL_ING_AOU_002 --> CL_ING_POU_001
    CL_ING_AOU_002 --> CL_ING_POU_004
    CL_ING_AOU_002 --> CL_PPR_DOM_011
    CL_ING_AOU_002 --> CL_SHR_CFG_003
    CL_ING_AOU_002 --> CL_SHR_DOM_002
    CL_ING_AOU_002 --> CL_SHR_DOM_003
    CL_ING_AOU_003 --> CL_ING_POU_004
    CL_ING_AOU_003 --> CL_PPR_DOM_002
    CL_ING_AOU_003 --> CL_SHR_CFG_003
    CL_ING_AOU_004 --> CL_PPR_DOM_001
    CL_ING_AOU_004 --> CL_PPR_DOM_002
    CL_ING_AOU_004 --> CL_PPR_DOM_003
    CL_ING_AOU_004 --> CL_PPR_DOM_004
    CL_ING_AOU_004 --> CL_PPR_DOM_005
    CL_ING_AOU_004 --> CL_PPR_DOM_006
    CL_ING_AOU_004 --> CL_PPR_DOM_011
    CL_ING_AOU_004 --> CL_PPR_DOM_012
    CL_ING_AOU_004 --> CL_PPR_DOM_014
    CL_ING_AOU_004 --> CL_PPR_DOM_015
    CL_ING_AOU_004 --> CL_PPR_DOM_016
    CL_ING_AOU_004 --> CL_PPR_DOM_017
    CL_ING_AOU_005 --> CL_PPR_DOM_011
    CL_ING_AOU_005 --> CL_PPR_DOM_016
    CL_ING_AOU_006 --> CL_ING_POU_003
    CL_ING_AOU_006 --> CL_PPR_DOM_003
    CL_ING_AOU_006 --> CL_PPR_DOM_011
    CL_ING_AOU_006 --> CL_PPR_DOM_012
    CL_ING_AOU_006 --> CL_PPR_DOM_015
    CL_ING_AOU_006 --> CL_PPR_DOM_016
    CL_ING_AOU_006 --> CL_PPR_DOM_017
    CL_ING_AOU_007 --> CL_ING_POU_003
    CL_ING_AOU_007 --> CL_PPR_DOM_011
    CL_ING_AOU_007 --> CL_PPR_DOM_012
    CL_ING_AOU_007 --> CL_PPR_DOM_015
    CL_ING_AOU_007 --> CL_PPR_DOM_016
    CL_ING_AOU_007 --> CL_PPR_DOM_017
    CL_ING_AOU_008 --> CL_ING_POU_004
    CL_ING_AOU_008 --> CL_SHR_DOM_002
    CL_ING_AOU_008 --> CL_SHR_DOM_003
    CL_ING_AOU_009 --> CL_ING_POU_003
    CL_ING_AOU_009 --> CL_ING_POU_004
    CL_ING_AOU_009 --> CL_PPR_DOM_003
    CL_ING_AOU_009 --> CL_PPR_DOM_011
    CL_ING_AOU_009 --> CL_PPR_DOM_012
    CL_ING_AOU_009 --> CL_PPR_DOM_015
    CL_ING_AOU_009 --> CL_PPR_DOM_016
    CL_ING_AOU_009 --> CL_PPR_DOM_017
    CL_ING_AOU_009 --> CL_SHR_CFG_003
    CL_ING_APP_001 --> CL_ING_DOM_001
    CL_ING_APP_001 --> CL_ING_PIN_001
    CL_ING_APP_001 --> CL_ING_POU_001
    CL_ING_APP_001 --> CL_ING_POU_002
    CL_ING_APP_001 --> CL_ING_POU_003
    CL_ING_APP_001 --> CL_PPR_DOM_003
    CL_ING_APP_001 --> CL_PPR_DOM_011
    CL_ING_CFG_001 --> CL_ING_DOM_002
    CL_ING_CFG_001 --> CL_SHR_CFG_003
    CL_ING_DOM_002 --> CL_SHR_DOM_002
    CL_ING_DOM_002 --> CL_SHR_DOM_003
    CL_ING_PIN_001 --> CL_ING_DOM_001
    CL_ING_POU_001 --> CL_PPR_DOM_011
    CL_ING_POU_002 --> CL_PPR_DOM_011
    CL_ING_POU_003 --> CL_PPR_DOM_011
    CL_ING_POU_003 --> CL_PPR_DOM_012
    CL_JOB_SQL_001 -.->|"table"| CL_LNS_AOU_001
    CL_JOB_SQL_001 --> CL_PPR_SQL_001
    CL_LNS_AIN_001 --> CL_LNS_DOM_001
    CL_LNS_AIN_001 --> CL_LNS_DOM_004
    CL_LNS_AIN_002 --> CL_LNS_PIN_002
    CL_LNS_AIN_003 --> CL_LNS_AIN_001
    CL_LNS_AIN_003 --> CL_LNS_AIN_002
    CL_LNS_AIN_003 -.->|"endpoint"| CL_LNS_API_001
    CL_LNS_AIN_003 --> CL_LNS_DOM_004
    CL_LNS_AIN_003 --> CL_LNS_PIN_001
    CL_LNS_AIN_003 --> CL_LNS_PIN_002
    CL_LNS_AIN_003 --> CL_SHR_DOM_001
    CL_LNS_AOU_001 --> CL_LNS_DOM_001
    CL_LNS_AOU_001 --> CL_LNS_DOM_003
    CL_LNS_AOU_001 --> CL_LNS_DOM_004
    CL_LNS_AOU_001 --> CL_LNS_DOM_005
    CL_LNS_AOU_001 --> CL_LNS_PIN_002
    CL_LNS_AOU_001 --> CL_LNS_POU_001
    CL_LNS_AOU_001 --> CL_LNS_POU_002
    CL_LNS_AOU_001 -.->|"table"| CL_LNS_SQL_001
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_AOU_001
    CL_LNS_AOU_001 --> CL_PPR_DOM_014
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_LNS_AOU_001 --> CL_SHR_DOM_001
    CL_LNS_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_LNS_AOU_002 --> CL_LNS_DOM_001
    CL_LNS_AOU_002 --> CL_LNS_DOM_003
    CL_LNS_AOU_002 --> CL_LNS_DOM_004
    CL_LNS_AOU_002 --> CL_LNS_DOM_005
    CL_LNS_AOU_002 --> CL_LNS_POU_003
    CL_LNS_AOU_002 --> CL_SHR_CFG_003
    CL_LNS_AOU_002 --> CL_SHR_DOM_002
    CL_LNS_AOU_002 --> CL_SHR_DOM_003
    CL_LNS_API_001 --> CL_LNS_MDL_001
    CL_LNS_API_001 --> CL_SHR_API_001
    CL_LNS_APP_001 --> CL_LNS_DOM_004
    CL_LNS_APP_001 --> CL_LNS_PIN_001
    CL_LNS_APP_001 --> CL_LNS_POU_001
    CL_LNS_APP_001 --> CL_SHR_DOM_001
    CL_LNS_APP_001 --> CL_SHR_DOM_002
    CL_LNS_APP_001 --> CL_SHR_DOM_003
    CL_LNS_APP_002 --> CL_LNS_DOM_004
    CL_LNS_APP_002 --> CL_LNS_DOM_005
    CL_LNS_APP_002 --> CL_LNS_PIN_002
    CL_LNS_APP_002 --> CL_LNS_POU_001
    CL_LNS_APP_002 --> CL_LNS_POU_002
    CL_LNS_APP_002 --> CL_LNS_POU_003
    CL_LNS_APP_002 --> CL_SHR_CFG_003
    CL_LNS_APP_002 --> CL_SHR_DOM_001
    CL_LNS_APP_002 --> CL_SHR_DOM_002
    CL_LNS_APP_002 --> CL_SHR_DOM_003
    CL_LNS_CMP_001 --> CL_LNS_HOK_001
    CL_LNS_CMP_001 --> CL_LNS_MDL_001
    CL_LNS_DOM_004 --> CL_LNS_DOM_001
    CL_LNS_DOM_004 --> CL_LNS_DOM_003
    CL_LNS_DOM_004 --> CL_SHR_DOM_001
    CL_LNS_DOM_005 --> CL_PPR_DOM_014
    CL_LNS_DOM_005 --> CL_SHR_DOM_001
    CL_LNS_HOK_001 --> CL_LNS_API_001
    CL_LNS_HOK_001 --> CL_LNS_MDL_001
    CL_LNS_PIN_001 --> CL_LNS_DOM_004
    CL_LNS_PIN_001 --> CL_SHR_DOM_001
    CL_LNS_PIN_002 --> CL_SHR_DOM_001
    CL_LNS_POU_001 --> CL_LNS_DOM_004
    CL_LNS_POU_001 --> CL_LNS_PIN_002
    CL_LNS_POU_001 --> CL_SHR_DOM_001
    CL_LNS_POU_002 --> CL_LNS_DOM_005
    CL_LNS_POU_002 --> CL_SHR_DOM_001
    CL_LNS_POU_003 --> CL_LNS_DOM_004
    CL_LNS_POU_003 --> CL_LNS_DOM_005
    CL_LNS_SQL_001 --> CL_PPR_SQL_001
    CL_PPR_AIN_001 --> CL_PPR_DOM_010
    CL_PPR_AIN_002 --> CL_PPR_AIN_001
    CL_PPR_AIN_002 -.->|"endpoint"| CL_PPR_API_001
    CL_PPR_AIN_002 --> CL_PPR_DOM_004
    CL_PPR_AIN_002 --> CL_PPR_DOM_007
    CL_PPR_AIN_002 --> CL_PPR_DOM_008
    CL_PPR_AIN_002 --> CL_PPR_DOM_009
    CL_PPR_AIN_002 --> CL_PPR_DOM_012
    CL_PPR_AIN_002 --> CL_PPR_DOM_013
    CL_PPR_AIN_002 --> CL_PPR_PIN_001
    CL_PPR_AOU_001 --> CL_PPR_DOM_004
    CL_PPR_AOU_001 --> CL_PPR_DOM_007
    CL_PPR_AOU_001 --> CL_PPR_DOM_008
    CL_PPR_AOU_001 --> CL_PPR_DOM_009
    CL_PPR_AOU_001 --> CL_PPR_DOM_010
    CL_PPR_AOU_001 --> CL_PPR_DOM_012
    CL_PPR_AOU_001 --> CL_PPR_DOM_013
    CL_PPR_AOU_001 --> CL_PPR_DOM_014
    CL_PPR_AOU_001 --> CL_PPR_POU_001
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_PPR_AOU_001 --> CL_SHR_DOM_001
    CL_PPR_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_API_001 --> CL_PPR_MDL_001
    CL_PPR_API_001 --> CL_SHR_API_001
    CL_PPR_APP_001 --> CL_PPR_DOM_007
    CL_PPR_APP_001 --> CL_PPR_DOM_008
    CL_PPR_APP_001 --> CL_PPR_DOM_009
    CL_PPR_APP_001 --> CL_PPR_DOM_010
    CL_PPR_APP_001 --> CL_PPR_PIN_001
    CL_PPR_APP_001 --> CL_PPR_POU_001
    CL_PPR_CFG_001 --> CL_PPR_DOM_004
    CL_PPR_CFG_001 --> CL_PPR_DOM_005
    CL_PPR_CFG_001 --> CL_PPR_DOM_006
    CL_PPR_CFG_001 --> CL_PPR_DOM_017
    CL_PPR_CMP_001 --> CL_PPR_HOK_001
    CL_PPR_CMP_001 --> CL_PPR_MDL_001
    CL_PPR_DOM_005 --> CL_PPR_DOM_004
    CL_PPR_DOM_009 --> CL_PPR_DOM_004
    CL_PPR_DOM_009 --> CL_PPR_DOM_007
    CL_PPR_DOM_009 --> CL_PPR_DOM_008
    CL_PPR_DOM_009 --> CL_PPR_DOM_012
    CL_PPR_DOM_009 --> CL_PPR_DOM_013
    CL_PPR_DOM_010 --> CL_PPR_DOM_004
    CL_PPR_DOM_010 --> CL_PPR_DOM_012
    CL_PPR_DOM_010 --> CL_PPR_DOM_013
    CL_PPR_DOM_010 --> CL_PPR_DOM_014
    CL_PPR_DOM_010 --> CL_SHR_DOM_001
    CL_PPR_DOM_011 --> CL_PPR_DOM_003
    CL_PPR_DOM_011 --> CL_PPR_DOM_004
    CL_PPR_DOM_011 --> CL_PPR_DOM_016
    CL_PPR_DOM_016 --> CL_PPR_DOM_012
    CL_PPR_DOM_016 --> CL_PPR_DOM_013
    CL_PPR_DOM_016 --> CL_PPR_DOM_014
    CL_PPR_DOM_016 --> CL_PPR_DOM_015
    CL_PPR_DOM_017 --> CL_PPR_DOM_004
    CL_PPR_DOM_017 --> CL_PPR_DOM_013
    CL_PPR_DOM_017 --> CL_PPR_DOM_014
    CL_PPR_DOM_017 --> CL_PPR_DOM_015
    CL_PPR_HOK_001 --> CL_PPR_API_001
    CL_PPR_HOK_001 --> CL_PPR_MDL_001
    CL_PPR_PIN_001 --> CL_PPR_DOM_009
    CL_PPR_PIN_001 --> CL_PPR_DOM_010
    CL_PPR_POU_001 --> CL_PPR_DOM_009
    CL_PPR_POU_001 --> CL_PPR_DOM_010
    CL_PPR_SQL_001 -.->|"table"| CL_PPR_SQL_002
    CL_PPR_SQL_001 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_SQL_002 --> CL_PPR_SQL_001
    CL_PPR_SQL_002 -.->|"table"| CL_TRE_AOU_001
    CL_SHR_AIN_001 --> CL_SHR_DOM_002
    CL_SHR_AIN_001 --> CL_SHR_DOM_003
    CL_SHR_AIN_002 --> CL_SHR_AIN_003
    CL_SHR_AIN_002 -.->|"endpoint"| CL_SHR_API_001
    CL_SHR_AIN_002 --> CL_SHR_CFG_003
    CL_SHR_API_001 --> CL_SHR_MDL_001
    CL_SHR_CFG_004 --> CL_SHR_CMP_001
    CL_SHR_CMP_001 --> CL_LNS_CMP_001
    CL_SHR_CMP_001 --> CL_PPR_CMP_001
    CL_SHR_CMP_001 --> CL_SHR_HOK_001
    CL_SHR_DOM_003 --> CL_SHR_DOM_002
    CL_SHR_HOK_001 --> CL_SHR_API_001
    CL_SHR_HOK_001 --> CL_SHR_MDL_001
    CL_TRE_AIN_001 --> CL_TRE_DOM_004
    CL_TRE_AIN_002 --> CL_SHR_DOM_001
    CL_TRE_AIN_002 --> CL_TRE_AIN_001
    CL_TRE_AIN_002 --> CL_TRE_PIN_001
    CL_TRE_AOU_001 --> CL_PPR_DOM_004
    CL_TRE_AOU_001 --> CL_PPR_DOM_013
    CL_TRE_AOU_001 --> CL_PPR_DOM_014
    CL_TRE_AOU_001 --> CL_SHR_DOM_001
    CL_TRE_AOU_001 --> CL_TRE_DOM_002
    CL_TRE_AOU_001 --> CL_TRE_DOM_003
    CL_TRE_AOU_001 --> CL_TRE_POU_001
    CL_TRE_AOU_001 -.->|"table"| CL_TRE_SQL_001
    CL_TRE_AOU_002 --> CL_TRE_DOM_004
    CL_TRE_AOU_002 --> CL_TRE_POU_002
    CL_TRE_APP_001 --> CL_SHR_DOM_001
    CL_TRE_APP_001 --> CL_SHR_DOM_002
    CL_TRE_APP_001 --> CL_SHR_DOM_003
    CL_TRE_APP_001 --> CL_TRE_DOM_004
    CL_TRE_APP_001 --> CL_TRE_DOM_005
    CL_TRE_APP_001 --> CL_TRE_PIN_001
    CL_TRE_APP_001 --> CL_TRE_POU_001
    CL_TRE_APP_001 --> CL_TRE_POU_002
    CL_TRE_CFG_001 --> CL_TRE_DOM_005
    CL_TRE_DOM_003 --> CL_PPR_DOM_004
    CL_TRE_DOM_003 --> CL_PPR_DOM_013
    CL_TRE_DOM_003 --> CL_PPR_DOM_014
    CL_TRE_DOM_004 --> CL_PPR_DOM_004
    CL_TRE_DOM_004 --> CL_PPR_DOM_013
    CL_TRE_DOM_004 --> CL_PPR_DOM_014
    CL_TRE_DOM_004 --> CL_TRE_DOM_001
    CL_TRE_DOM_005 --> CL_PPR_DOM_014
    CL_TRE_DOM_005 --> CL_TRE_DOM_001
    CL_TRE_DOM_005 --> CL_TRE_DOM_002
    CL_TRE_DOM_005 --> CL_TRE_DOM_003
    CL_TRE_DOM_005 --> CL_TRE_DOM_004
    CL_TRE_MDL_001 --> CL_PPR_MDL_001
    CL_TRE_PIN_001 --> CL_SHR_DOM_001
    CL_TRE_PIN_001 --> CL_TRE_DOM_004
    CL_TRE_POU_001 --> CL_SHR_DOM_001
    CL_TRE_POU_001 --> CL_TRE_DOM_002
    CL_TRE_POU_001 --> CL_TRE_DOM_003
    CL_TRE_POU_002 --> CL_TRE_DOM_004
    CL_TRE_SQL_001 --> CL_PPR_SQL_001
```

## 3. 고영향도(High Fan-In) 핵심 모듈 및 폭발 반경

| Component ID | Feature / Layer | 직속 역참조 (`used_by`) | 크로스스택 링크 | 연관 테스트 |
| --- | --- | --- | --- | --- |
| `CL-SHR-DOM-001` | `shared/domain` | `17` | `0` | `2` |
| `CL-PPR-DOM-004` | `paper/domain` | `12` | `0` | `4` |
| `CL-PPR-DOM-011` | `paper/domain` | `11` | `0` | `2` |
| `CL-PPR-DOM-014` | `paper/domain` | `11` | `0` | `5` |
| `CL-PPR-DOM-012` | `paper/domain` | `10` | `0` | `3` |
| `CL-LNS-DOM-004` | `lens/domain` | `9` | `0` | `1` |
| `CL-PPR-DOM-013` | `paper/domain` | `9` | `0` | `4` |
| `CL-SHR-DOM-002` | `shared/domain` | `9` | `0` | `4` |
| `CL-SHR-DOM-003` | `shared/domain` | `8` | `0` | `4` |
| `CL-SHR-CFG-003` | `shared/config` | `7` | `0` | `1` |
| `CL-PPR-DOM-003` | `paper/domain` | `6` | `0` | `2` |
| `CL-PPR-DOM-015` | `paper/domain` | `6` | `0` | `3` |
| `CL-PPR-DOM-016` | `paper/domain` | `6` | `0` | `2` |
| `CL-TRE-DOM-004` | `dependencytree/domain` | `6` | `0` | `1` |
| `CL-LNS-DOM-005` | `lens/domain` | `5` | `0` | `1` |
