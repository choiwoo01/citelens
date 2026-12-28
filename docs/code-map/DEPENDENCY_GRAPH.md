# CiteLens 의존성 그래프 (`DEPENDENCY_GRAPH.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. Feature 간 의존성 그래프

```mermaid
flowchart LR
    F_analysisjob["analysisjob"]
    F_dependencytree["dependencytree"]
    F_filterassist["filterassist"]
    F_ingestion["ingestion"]
    F_lens["lens"]
    F_paper["paper"]
    F_shared["shared"]
    F_analysisjob --> F_dependencytree
    F_analysisjob --> F_lens
    F_analysisjob --> F_paper
    F_analysisjob --> F_shared
    F_dependencytree --> F_paper
    F_dependencytree --> F_shared
    F_filterassist --> F_analysisjob
    F_filterassist --> F_dependencytree
    F_filterassist --> F_ingestion
    F_filterassist --> F_lens
    F_filterassist --> F_paper
    F_filterassist --> F_shared
    F_ingestion --> F_analysisjob
    F_ingestion --> F_dependencytree
    F_ingestion --> F_lens
    F_ingestion --> F_paper
    F_ingestion --> F_shared
    F_lens --> F_analysisjob
    F_lens --> F_dependencytree
    F_lens --> F_paper
    F_lens --> F_shared
    F_paper --> F_dependencytree
    F_paper --> F_shared
    F_shared --> F_dependencytree
    F_shared --> F_filterassist
    F_shared --> F_ingestion
    F_shared --> F_lens
    F_shared --> F_paper
```

## 2. 컴포넌트 의존성 및 크로스스택 그래프

```mermaid
flowchart LR
    CL_FLT_AIN_001["CL-FLT-AIN-001 (filterassist/adapter-in)"]
    CL_FLT_AIN_002["CL-FLT-AIN-002 (filterassist/adapter-in)"]
    CL_FLT_AOU_001["CL-FLT-AOU-001 (filterassist/adapter-out)"]
    CL_FLT_AOU_002["CL-FLT-AOU-002 (filterassist/adapter-out)"]
    CL_FLT_AOU_003["CL-FLT-AOU-003 (filterassist/adapter-out)"]
    CL_FLT_AOU_004["CL-FLT-AOU-004 (filterassist/adapter-out)"]
    CL_FLT_API_001["CL-FLT-API-001 (filterassist/api)"]
    CL_FLT_APP_001["CL-FLT-APP-001 (filterassist/application)"]
    CL_FLT_CFG_001["CL-FLT-CFG-001 (filterassist/config)"]
    CL_FLT_CMP_001["CL-FLT-CMP-001 (filterassist/components)"]
    CL_FLT_DOM_001["CL-FLT-DOM-001 (filterassist/domain)"]
    CL_FLT_DOM_002["CL-FLT-DOM-002 (filterassist/domain)"]
    CL_FLT_DOM_003["CL-FLT-DOM-003 (filterassist/domain)"]
    CL_FLT_DOM_004["CL-FLT-DOM-004 (filterassist/domain)"]
    CL_FLT_DOM_005["CL-FLT-DOM-005 (filterassist/domain)"]
    CL_FLT_DOM_006["CL-FLT-DOM-006 (filterassist/domain)"]
    CL_FLT_DOM_007["CL-FLT-DOM-007 (filterassist/domain)"]
    CL_FLT_DOM_008["CL-FLT-DOM-008 (filterassist/domain)"]
    CL_FLT_HOK_001["CL-FLT-HOK-001 (filterassist/hooks)"]
    CL_FLT_MDL_001["CL-FLT-MDL-001 (filterassist/model)"]
    CL_FLT_PIN_001["CL-FLT-PIN-001 (filterassist/port-in)"]
    CL_FLT_POU_001["CL-FLT-POU-001 (filterassist/port-out)"]
    CL_FLT_POU_002["CL-FLT-POU-002 (filterassist/port-out)"]
    CL_FLT_POU_003["CL-FLT-POU-003 (filterassist/port-out)"]
    CL_ING_AIN_001["CL-ING-AIN-001 (ingestion/adapter-in)"]
    CL_ING_AIN_002["CL-ING-AIN-002 (ingestion/adapter-in)"]
    CL_ING_AIN_003["CL-ING-AIN-003 (ingestion/adapter-in)"]
    CL_ING_AIN_004["CL-ING-AIN-004 (ingestion/adapter-in)"]
    CL_ING_AIN_005["CL-ING-AIN-005 (ingestion/adapter-in)"]
    CL_ING_AOU_001["CL-ING-AOU-001 (ingestion/adapter-out)"]
    CL_ING_AOU_002["CL-ING-AOU-002 (ingestion/adapter-out)"]
    CL_ING_AOU_003["CL-ING-AOU-003 (ingestion/adapter-out)"]
    CL_ING_AOU_004["CL-ING-AOU-004 (ingestion/adapter-out)"]
    CL_ING_AOU_005["CL-ING-AOU-005 (ingestion/adapter-out)"]
    CL_ING_AOU_006["CL-ING-AOU-006 (ingestion/adapter-out)"]
    CL_ING_AOU_007["CL-ING-AOU-007 (ingestion/adapter-out)"]
    CL_ING_AOU_008["CL-ING-AOU-008 (ingestion/adapter-out)"]
    CL_ING_AOU_009["CL-ING-AOU-009 (ingestion/adapter-out)"]
    CL_ING_AOU_010["CL-ING-AOU-010 (ingestion/adapter-out)"]
    CL_ING_AOU_011["CL-ING-AOU-011 (ingestion/adapter-out)"]
    CL_ING_AOU_012["CL-ING-AOU-012 (ingestion/adapter-out)"]
    CL_ING_AOU_013["CL-ING-AOU-013 (ingestion/adapter-out)"]
    CL_ING_AOU_014["CL-ING-AOU-014 (ingestion/adapter-out)"]
    CL_ING_AOU_015["CL-ING-AOU-015 (ingestion/adapter-out)"]
    CL_ING_AOU_016["CL-ING-AOU-016 (ingestion/adapter-out)"]
    CL_ING_AOU_017["CL-ING-AOU-017 (ingestion/adapter-out)"]
    CL_ING_AOU_018["CL-ING-AOU-018 (ingestion/adapter-out)"]
    CL_ING_AOU_019["CL-ING-AOU-019 (ingestion/adapter-out)"]
    CL_ING_AOU_020["CL-ING-AOU-020 (ingestion/adapter-out)"]
    CL_ING_API_001["CL-ING-API-001 (ingestion/api)"]
    CL_ING_APP_001["CL-ING-APP-001 (ingestion/application)"]
    CL_ING_APP_002["CL-ING-APP-002 (ingestion/application)"]
    CL_ING_APP_003["CL-ING-APP-003 (ingestion/application)"]
    CL_ING_CFG_001["CL-ING-CFG-001 (ingestion/config)"]
    CL_ING_CMP_001["CL-ING-CMP-001 (ingestion/components)"]
    CL_ING_DOM_001["CL-ING-DOM-001 (ingestion/domain)"]
    CL_ING_DOM_002["CL-ING-DOM-002 (ingestion/domain)"]
    CL_ING_DOM_003["CL-ING-DOM-003 (ingestion/domain)"]
    CL_ING_DOM_004["CL-ING-DOM-004 (ingestion/domain)"]
    CL_ING_DOM_005["CL-ING-DOM-005 (ingestion/domain)"]
    CL_ING_DOM_006["CL-ING-DOM-006 (ingestion/domain)"]
    CL_ING_HOK_001["CL-ING-HOK-001 (ingestion/hooks)"]
    CL_ING_MDL_001["CL-ING-MDL-001 (ingestion/model)"]
    CL_ING_PIN_001["CL-ING-PIN-001 (ingestion/port-in)"]
    CL_ING_PIN_002["CL-ING-PIN-002 (ingestion/port-in)"]
    CL_ING_PIN_003["CL-ING-PIN-003 (ingestion/port-in)"]
    CL_ING_POU_001["CL-ING-POU-001 (ingestion/port-out)"]
    CL_ING_POU_002["CL-ING-POU-002 (ingestion/port-out)"]
    CL_ING_POU_003["CL-ING-POU-003 (ingestion/port-out)"]
    CL_ING_POU_004["CL-ING-POU-004 (ingestion/port-out)"]
    CL_ING_POU_005["CL-ING-POU-005 (ingestion/port-out)"]
    CL_ING_POU_006["CL-ING-POU-006 (ingestion/port-out)"]
    CL_ING_POU_007["CL-ING-POU-007 (ingestion/port-out)"]
    CL_ING_POU_008["CL-ING-POU-008 (ingestion/port-out)"]
    CL_ING_POU_009["CL-ING-POU-009 (ingestion/port-out)"]
    CL_JOB_AIN_001["CL-JOB-AIN-001 (analysisjob/adapter-in)"]
    CL_JOB_AIN_002["CL-JOB-AIN-002 (analysisjob/adapter-in)"]
    CL_JOB_AIN_003["CL-JOB-AIN-003 (analysisjob/adapter-in)"]
    CL_JOB_AOU_001["CL-JOB-AOU-001 (analysisjob/adapter-out)"]
    CL_JOB_AOU_002["CL-JOB-AOU-002 (analysisjob/adapter-out)"]
    CL_JOB_APP_001["CL-JOB-APP-001 (analysisjob/application)"]
    CL_JOB_APP_002["CL-JOB-APP-002 (analysisjob/application)"]
    CL_JOB_APP_003["CL-JOB-APP-003 (analysisjob/application)"]
    CL_JOB_CFG_001["CL-JOB-CFG-001 (analysisjob/config)"]
    CL_JOB_DOM_001["CL-JOB-DOM-001 (analysisjob/domain)"]
    CL_JOB_DOM_002["CL-JOB-DOM-002 (analysisjob/domain)"]
    CL_JOB_DOM_003["CL-JOB-DOM-003 (analysisjob/domain)"]
    CL_JOB_DOM_004["CL-JOB-DOM-004 (analysisjob/domain)"]
    CL_JOB_PIN_001["CL-JOB-PIN-001 (analysisjob/port-in)"]
    CL_JOB_PIN_002["CL-JOB-PIN-002 (analysisjob/port-in)"]
    CL_JOB_PIN_003["CL-JOB-PIN-003 (analysisjob/port-in)"]
    CL_JOB_POU_001["CL-JOB-POU-001 (analysisjob/port-out)"]
    CL_JOB_POU_002["CL-JOB-POU-002 (analysisjob/port-out)"]
    CL_JOB_SQL_001["CL-JOB-SQL-001 (analysisjob/migration)"]
    CL_LNS_AIN_001["CL-LNS-AIN-001 (lens/adapter-in)"]
    CL_LNS_AIN_002["CL-LNS-AIN-002 (lens/adapter-in)"]
    CL_LNS_AIN_003["CL-LNS-AIN-003 (lens/adapter-in)"]
    CL_LNS_AIN_004["CL-LNS-AIN-004 (lens/adapter-in)"]
    CL_LNS_AIN_005["CL-LNS-AIN-005 (lens/adapter-in)"]
    CL_LNS_AIN_006["CL-LNS-AIN-006 (lens/adapter-in)"]
    CL_LNS_AIN_007["CL-LNS-AIN-007 (lens/adapter-in)"]
    CL_LNS_AOU_001["CL-LNS-AOU-001 (lens/adapter-out)"]
    CL_LNS_AOU_002["CL-LNS-AOU-002 (lens/adapter-out)"]
    CL_LNS_AOU_003["CL-LNS-AOU-003 (lens/adapter-out)"]
    CL_LNS_AOU_004["CL-LNS-AOU-004 (lens/adapter-out)"]
    CL_LNS_AOU_005["CL-LNS-AOU-005 (lens/adapter-out)"]
    CL_LNS_AOU_006["CL-LNS-AOU-006 (lens/adapter-out)"]
    CL_LNS_AOU_007["CL-LNS-AOU-007 (lens/adapter-out)"]
    CL_LNS_AOU_008["CL-LNS-AOU-008 (lens/adapter-out)"]
    CL_LNS_AOU_009["CL-LNS-AOU-009 (lens/adapter-out)"]
    CL_LNS_AOU_010["CL-LNS-AOU-010 (lens/adapter-out)"]
    CL_LNS_API_001["CL-LNS-API-001 (lens/api)"]
    CL_LNS_API_002["CL-LNS-API-002 (lens/api)"]
    CL_LNS_APP_001["CL-LNS-APP-001 (lens/application)"]
    CL_LNS_APP_002["CL-LNS-APP-002 (lens/application)"]
    CL_LNS_APP_003["CL-LNS-APP-003 (lens/application)"]
    CL_LNS_APP_004["CL-LNS-APP-004 (lens/application)"]
    CL_LNS_APP_005["CL-LNS-APP-005 (lens/application)"]
    CL_LNS_APP_006["CL-LNS-APP-006 (lens/application)"]
    CL_LNS_APP_007["CL-LNS-APP-007 (lens/application)"]
    CL_LNS_CFG_001["CL-LNS-CFG-001 (lens/config)"]
    CL_LNS_CMP_001["CL-LNS-CMP-001 (lens/components)"]
    CL_LNS_CMP_002["CL-LNS-CMP-002 (lens/components)"]
    CL_LNS_CMP_003["CL-LNS-CMP-003 (lens/components)"]
    CL_LNS_CMP_004["CL-LNS-CMP-004 (lens/components)"]
    CL_LNS_DOM_001["CL-LNS-DOM-001 (lens/domain)"]
    CL_LNS_DOM_002["CL-LNS-DOM-002 (lens/domain)"]
    CL_LNS_DOM_003["CL-LNS-DOM-003 (lens/domain)"]
    CL_LNS_DOM_004["CL-LNS-DOM-004 (lens/domain)"]
    CL_LNS_DOM_005["CL-LNS-DOM-005 (lens/domain)"]
    CL_LNS_DOM_006["CL-LNS-DOM-006 (lens/domain)"]
    CL_LNS_DOM_007["CL-LNS-DOM-007 (lens/domain)"]
    CL_LNS_DOM_008["CL-LNS-DOM-008 (lens/domain)"]
    CL_LNS_DOM_009["CL-LNS-DOM-009 (lens/domain)"]
    CL_LNS_DOM_010["CL-LNS-DOM-010 (lens/domain)"]
    CL_LNS_DOM_011["CL-LNS-DOM-011 (lens/domain)"]
    CL_LNS_DOM_012["CL-LNS-DOM-012 (lens/domain)"]
    CL_LNS_HOK_001["CL-LNS-HOK-001 (lens/hooks)"]
    CL_LNS_HOK_002["CL-LNS-HOK-002 (lens/hooks)"]
    CL_LNS_HOK_003["CL-LNS-HOK-003 (lens/hooks)"]
    CL_LNS_MDL_001["CL-LNS-MDL-001 (lens/model)"]
    CL_LNS_MDL_002["CL-LNS-MDL-002 (lens/model)"]
    CL_LNS_PIN_001["CL-LNS-PIN-001 (lens/port-in)"]
    CL_LNS_PIN_002["CL-LNS-PIN-002 (lens/port-in)"]
    CL_LNS_PIN_003["CL-LNS-PIN-003 (lens/port-in)"]
    CL_LNS_PIN_004["CL-LNS-PIN-004 (lens/port-in)"]
    CL_LNS_PIN_005["CL-LNS-PIN-005 (lens/port-in)"]
    CL_LNS_PIN_006["CL-LNS-PIN-006 (lens/port-in)"]
    CL_LNS_PIN_007["CL-LNS-PIN-007 (lens/port-in)"]
    CL_LNS_POU_001["CL-LNS-POU-001 (lens/port-out)"]
    CL_LNS_POU_002["CL-LNS-POU-002 (lens/port-out)"]
    CL_LNS_POU_003["CL-LNS-POU-003 (lens/port-out)"]
    CL_LNS_POU_004["CL-LNS-POU-004 (lens/port-out)"]
    CL_LNS_POU_005["CL-LNS-POU-005 (lens/port-out)"]
    CL_LNS_POU_006["CL-LNS-POU-006 (lens/port-out)"]
    CL_LNS_POU_007["CL-LNS-POU-007 (lens/port-out)"]
    CL_LNS_POU_008["CL-LNS-POU-008 (lens/port-out)"]
    CL_LNS_POU_009["CL-LNS-POU-009 (lens/port-out)"]
    CL_LNS_POU_010["CL-LNS-POU-010 (lens/port-out)"]
    CL_LNS_SQL_001["CL-LNS-SQL-001 (lens/migration)"]
    CL_LNS_SQL_002["CL-LNS-SQL-002 (lens/migration)"]
    CL_PPR_AIN_001["CL-PPR-AIN-001 (paper/adapter-in)"]
    CL_PPR_AIN_002["CL-PPR-AIN-002 (paper/adapter-in)"]
    CL_PPR_AIN_003["CL-PPR-AIN-003 (paper/adapter-in)"]
    CL_PPR_AIN_004["CL-PPR-AIN-004 (paper/adapter-in)"]
    CL_PPR_AOU_001["CL-PPR-AOU-001 (paper/adapter-out)"]
    CL_PPR_AOU_002["CL-PPR-AOU-002 (paper/adapter-out)"]
    CL_PPR_AOU_003["CL-PPR-AOU-003 (paper/adapter-out)"]
    CL_PPR_AOU_004["CL-PPR-AOU-004 (paper/adapter-out)"]
    CL_PPR_AOU_005["CL-PPR-AOU-005 (paper/adapter-out)"]
    CL_PPR_API_001["CL-PPR-API-001 (paper/api)"]
    CL_PPR_APP_001["CL-PPR-APP-001 (paper/application)"]
    CL_PPR_APP_002["CL-PPR-APP-002 (paper/application)"]
    CL_PPR_APP_003["CL-PPR-APP-003 (paper/application)"]
    CL_PPR_APP_004["CL-PPR-APP-004 (paper/application)"]
    CL_PPR_CFG_001["CL-PPR-CFG-001 (paper/config)"]
    CL_PPR_CMP_001["CL-PPR-CMP-001 (paper/components)"]
    CL_PPR_CMP_002["CL-PPR-CMP-002 (paper/components)"]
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
    CL_PPR_DOM_018["CL-PPR-DOM-018 (paper/domain)"]
    CL_PPR_DOM_019["CL-PPR-DOM-019 (paper/domain)"]
    CL_PPR_DOM_020["CL-PPR-DOM-020 (paper/domain)"]
    CL_PPR_DOM_021["CL-PPR-DOM-021 (paper/domain)"]
    CL_PPR_HOK_001["CL-PPR-HOK-001 (paper/hooks)"]
    CL_PPR_MDL_001["CL-PPR-MDL-001 (paper/model)"]
    CL_PPR_PIN_001["CL-PPR-PIN-001 (paper/port-in)"]
    CL_PPR_PIN_002["CL-PPR-PIN-002 (paper/port-in)"]
    CL_PPR_PIN_003["CL-PPR-PIN-003 (paper/port-in)"]
    CL_PPR_PIN_004["CL-PPR-PIN-004 (paper/port-in)"]
    CL_PPR_POU_001["CL-PPR-POU-001 (paper/port-out)"]
    CL_PPR_POU_002["CL-PPR-POU-002 (paper/port-out)"]
    CL_PPR_POU_003["CL-PPR-POU-003 (paper/port-out)"]
    CL_PPR_POU_004["CL-PPR-POU-004 (paper/port-out)"]
    CL_PPR_SQL_001["CL-PPR-SQL-001 (paper/migration)"]
    CL_PPR_SQL_002["CL-PPR-SQL-002 (paper/migration)"]
    CL_PPR_SQL_003["CL-PPR-SQL-003 (paper/migration)"]
    CL_PPR_SQL_004["CL-PPR-SQL-004 (paper/migration)"]
    CL_PPR_SQL_005["CL-PPR-SQL-005 (paper/migration)"]
    CL_SHR_AIN_001["CL-SHR-AIN-001 (shared/adapter-in)"]
    CL_SHR_AIN_002["CL-SHR-AIN-002 (shared/adapter-in)"]
    CL_SHR_AIN_003["CL-SHR-AIN-003 (shared/adapter-in)"]
    CL_SHR_API_001["CL-SHR-API-001 (shared/api)"]
    CL_SHR_CFG_001["CL-SHR-CFG-001 (shared/config)"]
    CL_SHR_CFG_002["CL-SHR-CFG-002 (shared/config)"]
    CL_SHR_CFG_003["CL-SHR-CFG-003 (shared/config)"]
    CL_SHR_CFG_004["CL-SHR-CFG-004 (shared/config)"]
    CL_SHR_CMP_001["CL-SHR-CMP-001 (shared/components)"]
    CL_SHR_CMP_002["CL-SHR-CMP-002 (shared/components)"]
    CL_SHR_CMP_003["CL-SHR-CMP-003 (shared/components)"]
    CL_SHR_CMP_004["CL-SHR-CMP-004 (shared/components)"]
    CL_SHR_DOM_001["CL-SHR-DOM-001 (shared/domain)"]
    CL_SHR_DOM_002["CL-SHR-DOM-002 (shared/domain)"]
    CL_SHR_DOM_003["CL-SHR-DOM-003 (shared/domain)"]
    CL_SHR_DOM_004["CL-SHR-DOM-004 (shared/domain)"]
    CL_SHR_HOK_001["CL-SHR-HOK-001 (shared/hooks)"]
    CL_SHR_HOK_002["CL-SHR-HOK-002 (shared/hooks)"]
    CL_SHR_HOK_003["CL-SHR-HOK-003 (shared/hooks)"]
    CL_SHR_MDL_001["CL-SHR-MDL-001 (shared/model)"]
    CL_SHR_MDL_002["CL-SHR-MDL-002 (shared/model)"]
    CL_SHR_MDL_003["CL-SHR-MDL-003 (shared/model)"]
    CL_TRE_AIN_001["CL-TRE-AIN-001 (dependencytree/adapter-in)"]
    CL_TRE_AIN_002["CL-TRE-AIN-002 (dependencytree/adapter-in)"]
    CL_TRE_AIN_003["CL-TRE-AIN-003 (dependencytree/adapter-in)"]
    CL_TRE_AIN_004["CL-TRE-AIN-004 (dependencytree/adapter-in)"]
    CL_TRE_AIN_005["CL-TRE-AIN-005 (dependencytree/adapter-in)"]
    CL_TRE_AIN_006["CL-TRE-AIN-006 (dependencytree/adapter-in)"]
    CL_TRE_AOU_001["CL-TRE-AOU-001 (dependencytree/adapter-out)"]
    CL_TRE_AOU_002["CL-TRE-AOU-002 (dependencytree/adapter-out)"]
    CL_TRE_AOU_003["CL-TRE-AOU-003 (dependencytree/adapter-out)"]
    CL_TRE_AOU_004["CL-TRE-AOU-004 (dependencytree/adapter-out)"]
    CL_TRE_AOU_005["CL-TRE-AOU-005 (dependencytree/adapter-out)"]
    CL_TRE_API_001["CL-TRE-API-001 (dependencytree/api)"]
    CL_TRE_APP_001["CL-TRE-APP-001 (dependencytree/application)"]
    CL_TRE_APP_002["CL-TRE-APP-002 (dependencytree/application)"]
    CL_TRE_APP_003["CL-TRE-APP-003 (dependencytree/application)"]
    CL_TRE_CFG_001["CL-TRE-CFG-001 (dependencytree/config)"]
    CL_TRE_CMP_001["CL-TRE-CMP-001 (dependencytree/components)"]
    CL_TRE_CMP_002["CL-TRE-CMP-002 (dependencytree/components)"]
    CL_TRE_CMP_003["CL-TRE-CMP-003 (dependencytree/components)"]
    CL_TRE_CMP_004["CL-TRE-CMP-004 (dependencytree/components)"]
    CL_TRE_CMP_005["CL-TRE-CMP-005 (dependencytree/components)"]
    CL_TRE_CMP_006["CL-TRE-CMP-006 (dependencytree/components)"]
    CL_TRE_DOM_001["CL-TRE-DOM-001 (dependencytree/domain)"]
    CL_TRE_DOM_002["CL-TRE-DOM-002 (dependencytree/domain)"]
    CL_TRE_DOM_003["CL-TRE-DOM-003 (dependencytree/domain)"]
    CL_TRE_DOM_004["CL-TRE-DOM-004 (dependencytree/domain)"]
    CL_TRE_DOM_005["CL-TRE-DOM-005 (dependencytree/domain)"]
    CL_TRE_DOM_006["CL-TRE-DOM-006 (dependencytree/domain)"]
    CL_TRE_DOM_007["CL-TRE-DOM-007 (dependencytree/domain)"]
    CL_TRE_DOM_008["CL-TRE-DOM-008 (dependencytree/domain)"]
    CL_TRE_DOM_009["CL-TRE-DOM-009 (dependencytree/domain)"]
    CL_TRE_DOM_010["CL-TRE-DOM-010 (dependencytree/domain)"]
    CL_TRE_DOM_011["CL-TRE-DOM-011 (dependencytree/domain)"]
    CL_TRE_DOM_012["CL-TRE-DOM-012 (dependencytree/domain)"]
    CL_TRE_HOK_001["CL-TRE-HOK-001 (dependencytree/hooks)"]
    CL_TRE_HOK_002["CL-TRE-HOK-002 (dependencytree/hooks)"]
    CL_TRE_HOK_003["CL-TRE-HOK-003 (dependencytree/hooks)"]
    CL_TRE_HOK_004["CL-TRE-HOK-004 (dependencytree/hooks)"]
    CL_TRE_MDL_001["CL-TRE-MDL-001 (dependencytree/model)"]
    CL_TRE_PIN_001["CL-TRE-PIN-001 (dependencytree/port-in)"]
    CL_TRE_PIN_002["CL-TRE-PIN-002 (dependencytree/port-in)"]
    CL_TRE_PIN_003["CL-TRE-PIN-003 (dependencytree/port-in)"]
    CL_TRE_POU_001["CL-TRE-POU-001 (dependencytree/port-out)"]
    CL_TRE_POU_002["CL-TRE-POU-002 (dependencytree/port-out)"]
    CL_TRE_POU_003["CL-TRE-POU-003 (dependencytree/port-out)"]
    CL_TRE_POU_004["CL-TRE-POU-004 (dependencytree/port-out)"]
    CL_TRE_POU_005["CL-TRE-POU-005 (dependencytree/port-out)"]
    CL_TRE_SQL_001["CL-TRE-SQL-001 (dependencytree/migration)"]
    CL_TRE_SQL_002["CL-TRE-SQL-002 (dependencytree/migration)"]
    CL_FLT_AIN_001 --> CL_FLT_DOM_003
    CL_FLT_AIN_001 --> CL_FLT_DOM_004
    CL_FLT_AIN_001 --> CL_FLT_DOM_005
    CL_FLT_AIN_001 --> CL_PPR_DOM_010
    CL_FLT_AIN_002 --> CL_FLT_AIN_001
    CL_FLT_AIN_002 -.->|"endpoint"| CL_FLT_API_001
    CL_FLT_AIN_002 --> CL_FLT_PIN_001
    CL_FLT_AIN_002 --> CL_PPR_DOM_012
    CL_FLT_AOU_001 --> CL_FLT_DOM_001
    CL_FLT_AOU_001 --> CL_FLT_DOM_003
    CL_FLT_AOU_001 --> CL_FLT_POU_001
    CL_FLT_AOU_001 --> CL_PPR_DOM_004
    CL_FLT_AOU_001 --> CL_PPR_DOM_007
    CL_FLT_AOU_001 --> CL_PPR_DOM_012
    CL_FLT_AOU_001 --> CL_SHR_CFG_003
    CL_FLT_AOU_001 --> CL_SHR_DOM_002
    CL_FLT_AOU_001 --> CL_SHR_DOM_003
    CL_FLT_AOU_002 --> CL_FLT_AOU_004
    CL_FLT_AOU_002 --> CL_FLT_DOM_002
    CL_FLT_AOU_002 --> CL_FLT_DOM_003
    CL_FLT_AOU_002 --> CL_FLT_DOM_005
    CL_FLT_AOU_002 --> CL_FLT_POU_002
    CL_FLT_AOU_002 -.->|"table"| CL_ING_AOU_001
    CL_FLT_AOU_002 -.->|"table"| CL_ING_AOU_019
    CL_FLT_AOU_002 -.->|"table"| CL_JOB_AOU_001
    CL_FLT_AOU_002 -.->|"table"| CL_LNS_AOU_001
    CL_FLT_AOU_002 -.->|"table"| CL_LNS_AOU_005
    CL_FLT_AOU_002 -.->|"table"| CL_LNS_AOU_007
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_AOU_001
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_AOU_003
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_AOU_004
    CL_FLT_AOU_002 --> CL_PPR_DOM_007
    CL_FLT_AOU_002 --> CL_PPR_DOM_010
    CL_FLT_AOU_002 --> CL_PPR_DOM_012
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_SQL_001
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_SQL_002
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_SQL_003
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_SQL_004
    CL_FLT_AOU_002 -.->|"table"| CL_PPR_SQL_005
    CL_FLT_AOU_002 --> CL_SHR_CFG_003
    CL_FLT_AOU_002 -.->|"table"| CL_TRE_AOU_001
    CL_FLT_AOU_002 -.->|"table"| CL_TRE_AOU_003
    CL_FLT_AOU_002 -.->|"table"| CL_TRE_AOU_005
    CL_FLT_AOU_003 --> CL_FLT_DOM_003
    CL_FLT_AOU_003 --> CL_FLT_DOM_005
    CL_FLT_AOU_003 --> CL_FLT_POU_003
    CL_FLT_AOU_004 --> CL_PPR_DOM_004
    CL_FLT_AOU_004 --> CL_PPR_DOM_010
    CL_FLT_AOU_004 --> CL_PPR_DOM_012
    CL_FLT_AOU_004 --> CL_PPR_DOM_013
    CL_FLT_AOU_004 --> CL_PPR_DOM_014
    CL_FLT_AOU_004 --> CL_SHR_DOM_001
    CL_FLT_API_001 --> CL_FLT_MDL_001
    CL_FLT_API_001 --> CL_SHR_API_001
    CL_FLT_APP_001 --> CL_FLT_DOM_003
    CL_FLT_APP_001 --> CL_FLT_DOM_005
    CL_FLT_APP_001 --> CL_FLT_DOM_006
    CL_FLT_APP_001 --> CL_FLT_DOM_007
    CL_FLT_APP_001 --> CL_FLT_DOM_008
    CL_FLT_APP_001 --> CL_FLT_PIN_001
    CL_FLT_APP_001 --> CL_FLT_POU_001
    CL_FLT_APP_001 --> CL_FLT_POU_002
    CL_FLT_APP_001 --> CL_FLT_POU_003
    CL_FLT_APP_001 --> CL_PPR_DOM_012
    CL_FLT_APP_001 --> CL_SHR_CFG_003
    CL_FLT_APP_001 --> CL_SHR_DOM_002
    CL_FLT_APP_001 --> CL_SHR_DOM_003
    CL_FLT_CFG_001 --> CL_FLT_DOM_007
    CL_FLT_CFG_001 --> CL_FLT_DOM_008
    CL_FLT_CMP_001 --> CL_FLT_HOK_001
    CL_FLT_CMP_001 --> CL_FLT_MDL_001
    CL_FLT_CMP_001 --> CL_PPR_MDL_001
    CL_FLT_DOM_003 --> CL_FLT_DOM_001
    CL_FLT_DOM_003 --> CL_PPR_DOM_004
    CL_FLT_DOM_003 --> CL_PPR_DOM_007
    CL_FLT_DOM_005 --> CL_FLT_DOM_001
    CL_FLT_DOM_005 --> CL_FLT_DOM_002
    CL_FLT_DOM_005 --> CL_FLT_DOM_003
    CL_FLT_DOM_005 --> CL_FLT_DOM_004
    CL_FLT_DOM_005 --> CL_PPR_DOM_010
    CL_FLT_DOM_006 --> CL_FLT_DOM_003
    CL_FLT_DOM_006 --> CL_PPR_DOM_012
    CL_FLT_DOM_007 --> CL_FLT_DOM_001
    CL_FLT_DOM_007 --> CL_FLT_DOM_003
    CL_FLT_DOM_007 --> CL_PPR_DOM_004
    CL_FLT_DOM_007 --> CL_PPR_DOM_007
    CL_FLT_DOM_008 --> CL_FLT_DOM_003
    CL_FLT_DOM_008 --> CL_FLT_DOM_004
    CL_FLT_DOM_008 --> CL_FLT_DOM_005
    CL_FLT_DOM_008 --> CL_PPR_DOM_004
    CL_FLT_HOK_001 --> CL_FLT_API_001
    CL_FLT_HOK_001 --> CL_FLT_MDL_001
    CL_FLT_HOK_001 --> CL_PPR_MDL_001
    CL_FLT_MDL_001 --> CL_PPR_MDL_001
    CL_FLT_PIN_001 --> CL_FLT_DOM_005
    CL_FLT_PIN_001 --> CL_PPR_DOM_012
    CL_FLT_POU_001 --> CL_FLT_DOM_003
    CL_FLT_POU_001 --> CL_PPR_DOM_012
    CL_FLT_POU_002 --> CL_FLT_DOM_003
    CL_FLT_POU_002 --> CL_FLT_DOM_005
    CL_FLT_POU_002 --> CL_PPR_DOM_012
    CL_FLT_POU_003 --> CL_FLT_DOM_003
    CL_FLT_POU_003 --> CL_FLT_DOM_005
    CL_ING_AIN_001 --> CL_ING_DOM_001
    CL_ING_AIN_002 --> CL_ING_AIN_001
    CL_ING_AIN_002 --> CL_ING_DOM_001
    CL_ING_AIN_002 --> CL_ING_DOM_003
    CL_ING_AIN_002 --> CL_ING_PIN_001
    CL_ING_AIN_002 --> CL_SHR_CFG_003
    CL_ING_AIN_002 --> CL_SHR_DOM_002
    CL_ING_AIN_002 --> CL_SHR_DOM_003
    CL_ING_AIN_003 --> CL_ING_DOM_001
    CL_ING_AIN_003 --> CL_ING_DOM_003
    CL_ING_AIN_003 --> CL_ING_PIN_001
    CL_ING_AIN_004 --> CL_ING_DOM_006
    CL_ING_AIN_005 --> CL_ING_AIN_004
    CL_ING_AIN_005 -.->|"endpoint"| CL_ING_API_001
    CL_ING_AIN_005 --> CL_ING_DOM_006
    CL_ING_AIN_005 --> CL_ING_PIN_003
    CL_ING_AOU_001 --> CL_ING_AOU_005
    CL_ING_AOU_001 -.->|"table"| CL_ING_AOU_014
    CL_ING_AOU_001 --> CL_ING_AOU_016
    CL_ING_AOU_001 -.->|"table"| CL_ING_AOU_019
    CL_ING_AOU_001 --> CL_ING_POU_002
    CL_ING_AOU_001 -.->|"table"| CL_JOB_AOU_001
    CL_ING_AOU_001 -.->|"table"| CL_LNS_AOU_001
    CL_ING_AOU_001 -.->|"table"| CL_LNS_AOU_005
    CL_ING_AOU_001 -.->|"table"| CL_LNS_AOU_007
    CL_ING_AOU_001 -.->|"table"| CL_PPR_AOU_001
    CL_ING_AOU_001 -.->|"table"| CL_PPR_AOU_003
    CL_ING_AOU_001 -.->|"table"| CL_PPR_AOU_004
    CL_ING_AOU_001 --> CL_PPR_DOM_003
    CL_ING_AOU_001 --> CL_PPR_DOM_011
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_003
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_004
    CL_ING_AOU_001 -.->|"table"| CL_PPR_SQL_005
    CL_ING_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_ING_AOU_001 -.->|"table"| CL_TRE_AOU_003
    CL_ING_AOU_001 -.->|"table"| CL_TRE_AOU_005
    CL_ING_AOU_001 -.->|"table"| CL_TRE_SQL_001
    CL_ING_AOU_001 -.->|"table"| CL_TRE_SQL_002
    CL_ING_AOU_002 --> CL_ING_AOU_004
    CL_ING_AOU_002 --> CL_ING_AOU_017
    CL_ING_AOU_002 --> CL_ING_POU_001
    CL_ING_AOU_002 --> CL_ING_POU_004
    CL_ING_AOU_002 --> CL_ING_POU_005
    CL_ING_AOU_002 --> CL_PPR_DOM_011
    CL_ING_AOU_002 --> CL_SHR_CFG_003
    CL_ING_AOU_002 --> CL_SHR_DOM_002
    CL_ING_AOU_002 --> CL_SHR_DOM_003
    CL_ING_AOU_002 --> CL_SHR_DOM_004
    CL_ING_AOU_003 --> CL_ING_AOU_017
    CL_ING_AOU_003 --> CL_ING_AOU_018
    CL_ING_AOU_003 --> CL_ING_POU_004
    CL_ING_AOU_003 --> CL_ING_POU_009
    CL_ING_AOU_003 --> CL_PPR_DOM_002
    CL_ING_AOU_003 --> CL_PPR_DOM_011
    CL_ING_AOU_003 --> CL_SHR_CFG_003
    CL_ING_AOU_003 --> CL_SHR_DOM_004
    CL_ING_AOU_004 --> CL_ING_AOU_015
    CL_ING_AOU_004 --> CL_ING_AOU_020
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
    CL_ING_AOU_010 --> CL_ING_POU_003
    CL_ING_AOU_010 --> CL_ING_POU_004
    CL_ING_AOU_010 --> CL_PPR_DOM_003
    CL_ING_AOU_010 --> CL_PPR_DOM_011
    CL_ING_AOU_010 --> CL_PPR_DOM_012
    CL_ING_AOU_010 --> CL_PPR_DOM_015
    CL_ING_AOU_010 --> CL_PPR_DOM_016
    CL_ING_AOU_010 --> CL_PPR_DOM_017
    CL_ING_AOU_010 --> CL_SHR_CFG_003
    CL_ING_AOU_011 --> CL_ING_POU_003
    CL_ING_AOU_011 --> CL_ING_POU_004
    CL_ING_AOU_011 --> CL_PPR_DOM_003
    CL_ING_AOU_011 --> CL_PPR_DOM_011
    CL_ING_AOU_011 --> CL_PPR_DOM_012
    CL_ING_AOU_011 --> CL_SHR_CFG_003
    CL_ING_AOU_012 --> CL_ING_DOM_002
    CL_ING_AOU_012 --> CL_ING_POU_005
    CL_ING_AOU_012 --> CL_SHR_DOM_002
    CL_ING_AOU_012 --> CL_SHR_DOM_003
    CL_ING_AOU_013 --> CL_ING_POU_004
    CL_ING_AOU_013 --> CL_ING_POU_006
    CL_ING_AOU_013 --> CL_SHR_CFG_003
    CL_ING_AOU_014 -.->|"table"| CL_ING_AOU_019
    CL_ING_AOU_014 --> CL_ING_POU_007
    CL_ING_AOU_014 -.->|"table"| CL_LNS_AOU_001
    CL_ING_AOU_014 -.->|"table"| CL_PPR_SQL_001
    CL_ING_AOU_014 -.->|"table"| CL_PPR_SQL_002
    CL_ING_AOU_014 -.->|"table"| CL_PPR_SQL_005
    CL_ING_AOU_014 --> CL_SHR_DOM_001
    CL_ING_AOU_014 -.->|"table"| CL_TRE_AOU_001
    CL_ING_AOU_014 -.->|"table"| CL_TRE_AOU_003
    CL_ING_AOU_014 -.->|"table"| CL_TRE_AOU_005
    CL_ING_AOU_014 --> CL_TRE_DOM_008
    CL_ING_AOU_014 -.->|"table"| CL_TRE_SQL_001
    CL_ING_AOU_014 -.->|"table"| CL_TRE_SQL_002
    CL_ING_AOU_015 --> CL_PPR_DOM_021
    CL_ING_AOU_016 -.->|"table"| CL_ING_AOU_019
    CL_ING_AOU_016 -.->|"table"| CL_LNS_AOU_007
    CL_ING_AOU_016 --> CL_PPR_DOM_011
    CL_ING_AOU_016 --> CL_PPR_DOM_021
    CL_ING_AOU_016 -.->|"table"| CL_PPR_SQL_004
    CL_ING_AOU_017 --> CL_SHR_DOM_002
    CL_ING_AOU_017 --> CL_SHR_DOM_003
    CL_ING_AOU_017 --> CL_SHR_DOM_004
    CL_ING_AOU_018 --> CL_PPR_DOM_002
    CL_ING_AOU_018 --> CL_PPR_DOM_003
    CL_ING_AOU_018 --> CL_PPR_DOM_004
    CL_ING_AOU_018 --> CL_PPR_DOM_011
    CL_ING_AOU_018 --> CL_PPR_DOM_012
    CL_ING_AOU_018 --> CL_PPR_DOM_013
    CL_ING_AOU_018 --> CL_PPR_DOM_014
    CL_ING_AOU_018 --> CL_PPR_DOM_016
    CL_ING_AOU_019 --> CL_ING_DOM_006
    CL_ING_AOU_019 --> CL_ING_POU_008
    CL_ING_AOU_019 -.->|"table"| CL_JOB_AOU_001
    CL_ING_AOU_019 -.->|"table"| CL_LNS_AOU_001
    CL_ING_AOU_019 -.->|"table"| CL_LNS_AOU_005
    CL_ING_AOU_019 -.->|"table"| CL_LNS_AOU_007
    CL_ING_AOU_019 -.->|"table"| CL_PPR_AOU_001
    CL_ING_AOU_019 -.->|"table"| CL_PPR_AOU_003
    CL_ING_AOU_019 -.->|"table"| CL_PPR_AOU_004
    CL_ING_AOU_019 --> CL_PPR_DOM_003
    CL_ING_AOU_019 --> CL_PPR_DOM_004
    CL_ING_AOU_019 --> CL_PPR_DOM_012
    CL_ING_AOU_019 --> CL_PPR_DOM_013
    CL_ING_AOU_019 --> CL_PPR_DOM_014
    CL_ING_AOU_019 -.->|"table"| CL_PPR_SQL_001
    CL_ING_AOU_019 -.->|"table"| CL_PPR_SQL_002
    CL_ING_AOU_019 -.->|"table"| CL_PPR_SQL_003
    CL_ING_AOU_019 -.->|"table"| CL_PPR_SQL_004
    CL_ING_AOU_019 -.->|"table"| CL_PPR_SQL_005
    CL_ING_AOU_019 -.->|"table"| CL_TRE_AOU_001
    CL_ING_AOU_019 -.->|"table"| CL_TRE_AOU_003
    CL_ING_AOU_019 -.->|"table"| CL_TRE_AOU_005
    CL_ING_AOU_019 -.->|"table"| CL_TRE_SQL_002
    CL_ING_API_001 --> CL_ING_MDL_001
    CL_ING_API_001 --> CL_SHR_API_001
    CL_ING_APP_001 --> CL_ING_DOM_001
    CL_ING_APP_001 --> CL_ING_PIN_001
    CL_ING_APP_001 --> CL_ING_POU_001
    CL_ING_APP_001 --> CL_ING_POU_002
    CL_ING_APP_001 --> CL_ING_POU_003
    CL_ING_APP_001 --> CL_PPR_DOM_003
    CL_ING_APP_001 --> CL_PPR_DOM_011
    CL_ING_APP_002 --> CL_ING_DOM_004
    CL_ING_APP_002 --> CL_ING_PIN_002
    CL_ING_APP_002 --> CL_ING_POU_006
    CL_ING_APP_002 --> CL_ING_POU_007
    CL_ING_APP_002 --> CL_SHR_DOM_001
    CL_ING_APP_003 --> CL_ING_DOM_005
    CL_ING_APP_003 --> CL_ING_DOM_006
    CL_ING_APP_003 --> CL_ING_PIN_003
    CL_ING_APP_003 --> CL_ING_POU_001
    CL_ING_APP_003 --> CL_ING_POU_002
    CL_ING_APP_003 --> CL_ING_POU_003
    CL_ING_APP_003 --> CL_ING_POU_008
    CL_ING_APP_003 --> CL_ING_POU_009
    CL_ING_APP_003 --> CL_PPR_DOM_003
    CL_ING_APP_003 --> CL_PPR_DOM_011
    CL_ING_APP_003 --> CL_PPR_DOM_014
    CL_ING_APP_003 --> CL_PPR_PIN_004
    CL_ING_APP_003 --> CL_SHR_DOM_001
    CL_ING_APP_003 --> CL_SHR_DOM_002
    CL_ING_APP_003 --> CL_SHR_DOM_003
    CL_ING_APP_003 --> CL_SHR_DOM_004
    CL_ING_CFG_001 --> CL_ING_DOM_002
    CL_ING_CFG_001 --> CL_ING_DOM_003
    CL_ING_CFG_001 --> CL_ING_DOM_004
    CL_ING_CFG_001 --> CL_SHR_CFG_003
    CL_ING_CFG_001 --> CL_SHR_DOM_004
    CL_ING_CMP_001 --> CL_ING_HOK_001
    CL_ING_DOM_002 --> CL_SHR_DOM_002
    CL_ING_DOM_002 --> CL_SHR_DOM_003
    CL_ING_DOM_004 --> CL_TRE_DOM_007
    CL_ING_DOM_004 --> CL_TRE_DOM_008
    CL_ING_DOM_005 --> CL_PPR_DOM_001
    CL_ING_DOM_005 --> CL_PPR_DOM_002
    CL_ING_DOM_005 --> CL_SHR_DOM_002
    CL_ING_DOM_005 --> CL_SHR_DOM_003
    CL_ING_DOM_005 --> CL_SHR_DOM_004
    CL_ING_DOM_006 --> CL_PPR_DOM_004
    CL_ING_DOM_006 --> CL_PPR_DOM_012
    CL_ING_DOM_006 --> CL_PPR_DOM_013
    CL_ING_DOM_006 --> CL_PPR_DOM_014
    CL_ING_HOK_001 --> CL_ING_API_001
    CL_ING_HOK_001 --> CL_ING_MDL_001
    CL_ING_HOK_001 --> CL_SHR_API_001
    CL_ING_MDL_001 --> CL_PPR_MDL_001
    CL_ING_PIN_001 --> CL_ING_DOM_001
    CL_ING_PIN_002 --> CL_SHR_DOM_001
    CL_ING_PIN_003 --> CL_ING_DOM_006
    CL_ING_POU_001 --> CL_PPR_DOM_011
    CL_ING_POU_002 --> CL_PPR_DOM_011
    CL_ING_POU_003 --> CL_PPR_DOM_011
    CL_ING_POU_003 --> CL_PPR_DOM_012
    CL_ING_POU_007 --> CL_SHR_DOM_001
    CL_ING_POU_007 --> CL_TRE_DOM_007
    CL_ING_POU_008 --> CL_ING_DOM_006
    CL_ING_POU_008 --> CL_PPR_DOM_003
    CL_ING_POU_009 --> CL_PPR_DOM_011
    CL_JOB_AIN_001 --> CL_JOB_DOM_003
    CL_JOB_AIN_002 --> CL_JOB_AIN_001
    CL_JOB_AIN_002 --> CL_JOB_PIN_002
    CL_JOB_AIN_002 -.->|"endpoint"| CL_LNS_API_001
    CL_JOB_AIN_003 --> CL_JOB_PIN_003
    CL_JOB_AOU_001 --> CL_JOB_DOM_001
    CL_JOB_AOU_001 --> CL_JOB_DOM_002
    CL_JOB_AOU_001 --> CL_JOB_DOM_003
    CL_JOB_AOU_001 --> CL_JOB_DOM_004
    CL_JOB_AOU_001 --> CL_JOB_POU_001
    CL_JOB_AOU_001 -.->|"table"| CL_JOB_SQL_001
    CL_JOB_AOU_001 -.->|"table"| CL_LNS_AOU_001
    CL_JOB_AOU_001 -.->|"table"| CL_LNS_AOU_005
    CL_JOB_AOU_001 -.->|"table"| CL_LNS_AOU_007
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_AOU_001
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_AOU_003
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_AOU_004
    CL_JOB_AOU_001 --> CL_PPR_DOM_014
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_SQL_003
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_SQL_004
    CL_JOB_AOU_001 -.->|"table"| CL_PPR_SQL_005
    CL_JOB_AOU_001 --> CL_SHR_DOM_001
    CL_JOB_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_JOB_AOU_001 -.->|"table"| CL_TRE_AOU_003
    CL_JOB_AOU_001 -.->|"table"| CL_TRE_AOU_005
    CL_JOB_AOU_002 --> CL_JOB_POU_002
    CL_JOB_APP_001 --> CL_JOB_DOM_001
    CL_JOB_APP_001 --> CL_JOB_DOM_002
    CL_JOB_APP_001 --> CL_JOB_DOM_003
    CL_JOB_APP_001 --> CL_JOB_PIN_001
    CL_JOB_APP_001 --> CL_JOB_POU_001
    CL_JOB_APP_001 --> CL_JOB_POU_002
    CL_JOB_APP_001 --> CL_PPR_DOM_014
    CL_JOB_APP_001 --> CL_SHR_CFG_003
    CL_JOB_APP_001 --> CL_SHR_DOM_002
    CL_JOB_APP_001 --> CL_SHR_DOM_003
    CL_JOB_APP_002 --> CL_JOB_DOM_003
    CL_JOB_APP_002 --> CL_JOB_PIN_002
    CL_JOB_APP_002 --> CL_JOB_POU_001
    CL_JOB_APP_002 --> CL_SHR_DOM_002
    CL_JOB_APP_002 --> CL_SHR_DOM_003
    CL_JOB_APP_003 --> CL_JOB_DOM_001
    CL_JOB_APP_003 --> CL_JOB_DOM_003
    CL_JOB_APP_003 --> CL_JOB_DOM_004
    CL_JOB_APP_003 --> CL_JOB_PIN_003
    CL_JOB_APP_003 --> CL_JOB_POU_001
    CL_JOB_APP_003 --> CL_LNS_PIN_003
    CL_JOB_APP_003 --> CL_SHR_CFG_003
    CL_JOB_APP_003 --> CL_SHR_DOM_003
    CL_JOB_DOM_003 --> CL_JOB_DOM_001
    CL_JOB_DOM_003 --> CL_JOB_DOM_002
    CL_JOB_DOM_003 --> CL_SHR_DOM_001
    CL_JOB_PIN_001 --> CL_JOB_DOM_002
    CL_JOB_PIN_001 --> CL_JOB_DOM_003
    CL_JOB_PIN_001 --> CL_SHR_DOM_001
    CL_JOB_PIN_002 --> CL_JOB_DOM_003
    CL_JOB_POU_001 --> CL_JOB_DOM_001
    CL_JOB_POU_001 --> CL_JOB_DOM_002
    CL_JOB_POU_001 --> CL_JOB_DOM_003
    CL_JOB_POU_001 --> CL_JOB_DOM_004
    CL_JOB_POU_001 --> CL_PPR_DOM_014
    CL_JOB_POU_001 --> CL_SHR_DOM_001
    CL_JOB_SQL_001 -.->|"table"| CL_LNS_AOU_001
    CL_JOB_SQL_001 --> CL_PPR_SQL_001
    CL_LNS_AIN_001 --> CL_LNS_DOM_001
    CL_LNS_AIN_001 --> CL_LNS_DOM_004
    CL_LNS_AIN_002 --> CL_JOB_DOM_003
    CL_LNS_AIN_002 --> CL_LNS_PIN_002
    CL_LNS_AIN_003 --> CL_JOB_DOM_002
    CL_LNS_AIN_003 --> CL_JOB_PIN_001
    CL_LNS_AIN_003 --> CL_LNS_AIN_001
    CL_LNS_AIN_003 --> CL_LNS_AIN_002
    CL_LNS_AIN_003 -.->|"endpoint"| CL_LNS_API_001
    CL_LNS_AIN_003 --> CL_LNS_DOM_004
    CL_LNS_AIN_003 --> CL_LNS_PIN_001
    CL_LNS_AIN_003 --> CL_LNS_PIN_002
    CL_LNS_AIN_003 --> CL_SHR_DOM_001
    CL_LNS_AIN_003 --> CL_SHR_DOM_002
    CL_LNS_AIN_003 --> CL_SHR_DOM_003
    CL_LNS_AIN_004 --> CL_LNS_DOM_004
    CL_LNS_AIN_004 --> CL_LNS_DOM_010
    CL_LNS_AIN_005 --> CL_LNS_AIN_004
    CL_LNS_AIN_005 -.->|"endpoint"| CL_LNS_API_002
    CL_LNS_AIN_005 --> CL_LNS_PIN_004
    CL_LNS_AIN_006 --> CL_LNS_DOM_011
    CL_LNS_AIN_007 --> CL_LNS_AIN_006
    CL_LNS_AIN_007 -.->|"endpoint"| CL_LNS_API_002
    CL_LNS_AIN_007 --> CL_LNS_DOM_011
    CL_LNS_AIN_007 --> CL_LNS_PIN_005
    CL_LNS_AIN_007 --> CL_LNS_PIN_006
    CL_LNS_AIN_007 --> CL_LNS_PIN_007
    CL_LNS_AIN_007 --> CL_SHR_DOM_001
    CL_LNS_AIN_007 --> CL_SHR_DOM_002
    CL_LNS_AIN_007 --> CL_SHR_DOM_003
    CL_LNS_AOU_001 -.->|"table"| CL_LNS_AOU_005
    CL_LNS_AOU_001 -.->|"table"| CL_LNS_AOU_007
    CL_LNS_AOU_001 --> CL_LNS_DOM_001
    CL_LNS_AOU_001 --> CL_LNS_DOM_003
    CL_LNS_AOU_001 --> CL_LNS_DOM_004
    CL_LNS_AOU_001 --> CL_LNS_DOM_005
    CL_LNS_AOU_001 --> CL_LNS_DOM_009
    CL_LNS_AOU_001 --> CL_LNS_PIN_002
    CL_LNS_AOU_001 --> CL_LNS_POU_001
    CL_LNS_AOU_001 --> CL_LNS_POU_002
    CL_LNS_AOU_001 -.->|"table"| CL_LNS_SQL_001
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_AOU_001
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_AOU_003
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_AOU_004
    CL_LNS_AOU_001 --> CL_PPR_DOM_012
    CL_LNS_AOU_001 --> CL_PPR_DOM_014
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_003
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_004
    CL_LNS_AOU_001 -.->|"table"| CL_PPR_SQL_005
    CL_LNS_AOU_001 --> CL_SHR_DOM_001
    CL_LNS_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_LNS_AOU_001 -.->|"table"| CL_TRE_AOU_003
    CL_LNS_AOU_001 -.->|"table"| CL_TRE_AOU_005
    CL_LNS_AOU_001 -.->|"table"| CL_TRE_SQL_002
    CL_LNS_AOU_002 --> CL_LNS_DOM_001
    CL_LNS_AOU_002 --> CL_LNS_DOM_003
    CL_LNS_AOU_002 --> CL_LNS_DOM_004
    CL_LNS_AOU_002 --> CL_LNS_DOM_005
    CL_LNS_AOU_002 --> CL_LNS_DOM_006
    CL_LNS_AOU_002 --> CL_LNS_POU_003
    CL_LNS_AOU_002 --> CL_SHR_CFG_003
    CL_LNS_AOU_002 --> CL_SHR_DOM_002
    CL_LNS_AOU_002 --> CL_SHR_DOM_003
    CL_LNS_AOU_003 --> CL_LNS_DOM_006
    CL_LNS_AOU_003 --> CL_LNS_DOM_009
    CL_LNS_AOU_003 --> CL_LNS_POU_004
    CL_LNS_AOU_003 --> CL_SHR_CFG_003
    CL_LNS_AOU_004 --> CL_LNS_DOM_006
    CL_LNS_AOU_004 --> CL_LNS_DOM_009
    CL_LNS_AOU_004 --> CL_LNS_POU_004
    CL_LNS_AOU_004 --> CL_SHR_CFG_003
    CL_LNS_AOU_005 -.->|"table"| CL_LNS_AOU_007
    CL_LNS_AOU_005 --> CL_LNS_DOM_001
    CL_LNS_AOU_005 --> CL_LNS_DOM_003
    CL_LNS_AOU_005 --> CL_LNS_DOM_004
    CL_LNS_AOU_005 --> CL_LNS_DOM_010
    CL_LNS_AOU_005 --> CL_LNS_POU_005
    CL_LNS_AOU_005 -.->|"table"| CL_LNS_SQL_001
    CL_LNS_AOU_005 -.->|"table"| CL_LNS_SQL_002
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_AOU_001
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_AOU_003
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_AOU_004
    CL_LNS_AOU_005 --> CL_PPR_DOM_014
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_SQL_001
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_SQL_002
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_SQL_003
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_SQL_004
    CL_LNS_AOU_005 -.->|"table"| CL_PPR_SQL_005
    CL_LNS_AOU_005 --> CL_SHR_DOM_001
    CL_LNS_AOU_005 -.->|"table"| CL_TRE_AOU_001
    CL_LNS_AOU_005 -.->|"table"| CL_TRE_AOU_003
    CL_LNS_AOU_005 -.->|"table"| CL_TRE_AOU_005
    CL_LNS_AOU_006 --> CL_LNS_DOM_001
    CL_LNS_AOU_006 --> CL_LNS_DOM_004
    CL_LNS_AOU_006 --> CL_LNS_DOM_010
    CL_LNS_AOU_006 --> CL_LNS_POU_006
    CL_LNS_AOU_006 --> CL_LNS_POU_010
    CL_LNS_AOU_006 --> CL_SHR_CFG_003
    CL_LNS_AOU_006 --> CL_SHR_DOM_002
    CL_LNS_AOU_006 --> CL_SHR_DOM_003
    CL_LNS_AOU_007 --> CL_LNS_DOM_001
    CL_LNS_AOU_007 --> CL_LNS_DOM_003
    CL_LNS_AOU_007 --> CL_LNS_DOM_004
    CL_LNS_AOU_007 --> CL_LNS_DOM_011
    CL_LNS_AOU_007 --> CL_LNS_POU_007
    CL_LNS_AOU_007 -.->|"table"| CL_LNS_SQL_001
    CL_LNS_AOU_007 -.->|"table"| CL_LNS_SQL_002
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_AOU_001
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_AOU_003
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_AOU_004
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_SQL_001
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_SQL_002
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_SQL_003
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_SQL_004
    CL_LNS_AOU_007 -.->|"table"| CL_PPR_SQL_005
    CL_LNS_AOU_007 --> CL_SHR_DOM_001
    CL_LNS_AOU_007 -.->|"table"| CL_TRE_AOU_001
    CL_LNS_AOU_007 -.->|"table"| CL_TRE_AOU_003
    CL_LNS_AOU_007 -.->|"table"| CL_TRE_AOU_005
    CL_LNS_AOU_008 --> CL_LNS_DOM_001
    CL_LNS_AOU_008 --> CL_LNS_DOM_004
    CL_LNS_AOU_008 --> CL_LNS_DOM_011
    CL_LNS_AOU_008 --> CL_LNS_POU_007
    CL_LNS_AOU_008 --> CL_LNS_POU_008
    CL_LNS_AOU_008 --> CL_LNS_POU_010
    CL_LNS_AOU_008 --> CL_SHR_CFG_003
    CL_LNS_AOU_008 --> CL_SHR_DOM_002
    CL_LNS_AOU_008 --> CL_SHR_DOM_003
    CL_LNS_AOU_009 --> CL_LNS_POU_009
    CL_LNS_AOU_010 --> CL_LNS_POU_010
    CL_LNS_AOU_010 --> CL_SHR_CFG_003
    CL_LNS_AOU_010 --> CL_SHR_DOM_002
    CL_LNS_AOU_010 --> CL_SHR_DOM_003
    CL_LNS_API_001 --> CL_LNS_MDL_001
    CL_LNS_API_001 --> CL_SHR_API_001
    CL_LNS_API_002 --> CL_LNS_MDL_002
    CL_LNS_API_002 --> CL_SHR_API_001
    CL_LNS_APP_001 --> CL_LNS_DOM_004
    CL_LNS_APP_001 --> CL_LNS_PIN_001
    CL_LNS_APP_001 --> CL_LNS_POU_001
    CL_LNS_APP_001 --> CL_SHR_DOM_001
    CL_LNS_APP_002 --> CL_LNS_DOM_001
    CL_LNS_APP_002 --> CL_LNS_DOM_002
    CL_LNS_APP_002 --> CL_LNS_DOM_004
    CL_LNS_APP_002 --> CL_LNS_DOM_005
    CL_LNS_APP_002 --> CL_LNS_DOM_006
    CL_LNS_APP_002 --> CL_LNS_DOM_008
    CL_LNS_APP_002 --> CL_LNS_PIN_002
    CL_LNS_APP_002 --> CL_LNS_POU_001
    CL_LNS_APP_002 --> CL_LNS_POU_002
    CL_LNS_APP_002 --> CL_LNS_POU_003
    CL_LNS_APP_002 --> CL_SHR_CFG_003
    CL_LNS_APP_002 --> CL_SHR_DOM_001
    CL_LNS_APP_002 --> CL_SHR_DOM_002
    CL_LNS_APP_002 --> CL_SHR_DOM_003
    CL_LNS_APP_003 --> CL_LNS_DOM_001
    CL_LNS_APP_003 --> CL_LNS_DOM_002
    CL_LNS_APP_003 --> CL_LNS_DOM_004
    CL_LNS_APP_003 --> CL_LNS_DOM_006
    CL_LNS_APP_003 --> CL_LNS_DOM_007
    CL_LNS_APP_003 --> CL_LNS_DOM_008
    CL_LNS_APP_003 --> CL_LNS_DOM_009
    CL_LNS_APP_003 --> CL_LNS_PIN_003
    CL_LNS_APP_003 --> CL_LNS_POU_001
    CL_LNS_APP_003 --> CL_LNS_POU_002
    CL_LNS_APP_003 --> CL_LNS_POU_003
    CL_LNS_APP_003 --> CL_LNS_POU_004
    CL_LNS_APP_003 --> CL_SHR_DOM_002
    CL_LNS_APP_003 --> CL_SHR_DOM_003
    CL_LNS_APP_003 --> CL_SHR_DOM_004
    CL_LNS_APP_004 --> CL_JOB_DOM_002
    CL_LNS_APP_004 --> CL_JOB_PIN_001
    CL_LNS_APP_004 --> CL_LNS_DOM_001
    CL_LNS_APP_004 --> CL_LNS_DOM_004
    CL_LNS_APP_004 --> CL_LNS_DOM_010
    CL_LNS_APP_004 --> CL_LNS_PIN_004
    CL_LNS_APP_004 --> CL_LNS_POU_005
    CL_LNS_APP_004 --> CL_LNS_POU_006
    CL_LNS_APP_004 --> CL_LNS_POU_009
    CL_LNS_APP_004 --> CL_PPR_DOM_014
    CL_LNS_APP_004 --> CL_SHR_DOM_001
    CL_LNS_APP_004 --> CL_SHR_DOM_002
    CL_LNS_APP_004 --> CL_SHR_DOM_003
    CL_LNS_APP_005 --> CL_LNS_DOM_011
    CL_LNS_APP_005 --> CL_LNS_PIN_005
    CL_LNS_APP_005 --> CL_LNS_POU_007
    CL_LNS_APP_005 --> CL_SHR_DOM_001
    CL_LNS_APP_005 --> CL_SHR_DOM_002
    CL_LNS_APP_005 --> CL_SHR_DOM_003
    CL_LNS_APP_006 --> CL_LNS_DOM_004
    CL_LNS_APP_006 --> CL_LNS_DOM_011
    CL_LNS_APP_006 --> CL_LNS_PIN_006
    CL_LNS_APP_006 --> CL_LNS_POU_007
    CL_LNS_APP_006 --> CL_SHR_DOM_002
    CL_LNS_APP_006 --> CL_SHR_DOM_003
    CL_LNS_APP_007 --> CL_LNS_DOM_004
    CL_LNS_APP_007 --> CL_LNS_DOM_011
    CL_LNS_APP_007 --> CL_LNS_DOM_012
    CL_LNS_APP_007 --> CL_LNS_PIN_007
    CL_LNS_APP_007 --> CL_LNS_POU_007
    CL_LNS_APP_007 --> CL_LNS_POU_008
    CL_LNS_APP_007 --> CL_LNS_POU_009
    CL_LNS_APP_007 --> CL_SHR_DOM_002
    CL_LNS_APP_007 --> CL_SHR_DOM_003
    CL_LNS_CFG_001 --> CL_LNS_DOM_007
    CL_LNS_CFG_001 --> CL_LNS_DOM_008
    CL_LNS_CMP_001 --> CL_LNS_CMP_002
    CL_LNS_CMP_001 --> CL_LNS_HOK_001
    CL_LNS_CMP_001 --> CL_LNS_MDL_001
    CL_LNS_CMP_002 --> CL_LNS_MDL_001
    CL_LNS_CMP_003 --> CL_LNS_HOK_002
    CL_LNS_CMP_003 --> CL_LNS_MDL_002
    CL_LNS_CMP_004 --> CL_LNS_HOK_003
    CL_LNS_DOM_004 --> CL_LNS_DOM_001
    CL_LNS_DOM_004 --> CL_LNS_DOM_003
    CL_LNS_DOM_004 --> CL_SHR_DOM_001
    CL_LNS_DOM_004 --> CL_SHR_DOM_004
    CL_LNS_DOM_005 --> CL_PPR_DOM_014
    CL_LNS_DOM_005 --> CL_SHR_DOM_001
    CL_LNS_DOM_006 --> CL_SHR_DOM_001
    CL_LNS_DOM_008 --> CL_LNS_DOM_001
    CL_LNS_DOM_008 --> CL_LNS_DOM_002
    CL_LNS_DOM_008 --> CL_LNS_DOM_004
    CL_LNS_DOM_008 --> CL_LNS_DOM_006
    CL_LNS_DOM_009 --> CL_PPR_DOM_012
    CL_LNS_DOM_009 --> CL_PPR_DOM_014
    CL_LNS_DOM_009 --> CL_SHR_DOM_001
    CL_LNS_DOM_010 --> CL_LNS_DOM_001
    CL_LNS_DOM_010 --> CL_LNS_DOM_004
    CL_LNS_DOM_010 --> CL_PPR_DOM_014
    CL_LNS_DOM_010 --> CL_SHR_DOM_001
    CL_LNS_DOM_011 --> CL_SHR_DOM_002
    CL_LNS_DOM_011 --> CL_SHR_DOM_003
    CL_LNS_DOM_012 --> CL_LNS_DOM_001
    CL_LNS_DOM_012 --> CL_LNS_DOM_004
    CL_LNS_DOM_012 --> CL_LNS_DOM_011
    CL_LNS_HOK_001 --> CL_LNS_API_001
    CL_LNS_HOK_001 --> CL_LNS_MDL_001
    CL_LNS_HOK_001 --> CL_SHR_API_001
    CL_LNS_HOK_002 --> CL_LNS_API_002
    CL_LNS_HOK_002 --> CL_LNS_MDL_002
    CL_LNS_HOK_002 --> CL_SHR_API_001
    CL_LNS_HOK_003 --> CL_LNS_API_002
    CL_LNS_HOK_003 --> CL_LNS_MDL_002
    CL_LNS_HOK_003 --> CL_SHR_API_001
    CL_LNS_MDL_002 --> CL_LNS_MDL_001
    CL_LNS_MDL_002 --> CL_PPR_MDL_001
    CL_LNS_PIN_001 --> CL_LNS_DOM_004
    CL_LNS_PIN_001 --> CL_SHR_DOM_001
    CL_LNS_PIN_002 --> CL_SHR_DOM_001
    CL_LNS_PIN_003 --> CL_LNS_DOM_004
    CL_LNS_PIN_003 --> CL_SHR_DOM_001
    CL_LNS_PIN_004 --> CL_LNS_DOM_010
    CL_LNS_PIN_005 --> CL_LNS_DOM_011
    CL_LNS_PIN_005 --> CL_SHR_DOM_001
    CL_LNS_PIN_006 --> CL_LNS_DOM_011
    CL_LNS_PIN_007 --> CL_LNS_DOM_011
    CL_LNS_POU_001 --> CL_LNS_DOM_004
    CL_LNS_POU_001 --> CL_LNS_PIN_002
    CL_LNS_POU_001 --> CL_SHR_DOM_001
    CL_LNS_POU_002 --> CL_LNS_DOM_005
    CL_LNS_POU_002 --> CL_LNS_DOM_009
    CL_LNS_POU_002 --> CL_SHR_DOM_001
    CL_LNS_POU_003 --> CL_LNS_DOM_001
    CL_LNS_POU_003 --> CL_LNS_DOM_004
    CL_LNS_POU_003 --> CL_LNS_DOM_005
    CL_LNS_POU_003 --> CL_LNS_DOM_006
    CL_LNS_POU_004 --> CL_LNS_DOM_006
    CL_LNS_POU_004 --> CL_LNS_DOM_009
    CL_LNS_POU_005 --> CL_LNS_DOM_004
    CL_LNS_POU_005 --> CL_LNS_DOM_010
    CL_LNS_POU_005 --> CL_PPR_DOM_014
    CL_LNS_POU_005 --> CL_SHR_DOM_001
    CL_LNS_POU_006 --> CL_LNS_DOM_004
    CL_LNS_POU_006 --> CL_LNS_DOM_010
    CL_LNS_POU_007 --> CL_LNS_DOM_004
    CL_LNS_POU_007 --> CL_LNS_DOM_011
    CL_LNS_POU_007 --> CL_SHR_DOM_001
    CL_LNS_POU_008 --> CL_LNS_DOM_011
    CL_LNS_POU_008 --> CL_LNS_POU_007
    CL_LNS_SQL_001 --> CL_PPR_SQL_001
    CL_LNS_SQL_002 --> CL_LNS_SQL_001
    CL_LNS_SQL_002 --> CL_PPR_SQL_004
    CL_PPR_AIN_001 --> CL_PPR_DOM_010
    CL_PPR_AIN_001 --> CL_PPR_DOM_020
    CL_PPR_AIN_002 --> CL_PPR_AIN_001
    CL_PPR_AIN_002 -.->|"endpoint"| CL_PPR_API_001
    CL_PPR_AIN_002 --> CL_PPR_DOM_004
    CL_PPR_AIN_002 --> CL_PPR_DOM_007
    CL_PPR_AIN_002 --> CL_PPR_DOM_008
    CL_PPR_AIN_002 --> CL_PPR_DOM_009
    CL_PPR_AIN_002 --> CL_PPR_DOM_012
    CL_PPR_AIN_002 --> CL_PPR_DOM_013
    CL_PPR_AIN_002 --> CL_PPR_PIN_001
    CL_PPR_AIN_003 --> CL_PPR_PIN_002
    CL_PPR_AIN_003 --> CL_SHR_CFG_003
    CL_PPR_AIN_003 --> CL_SHR_DOM_002
    CL_PPR_AIN_003 --> CL_SHR_DOM_003
    CL_PPR_AIN_004 --> CL_PPR_PIN_003
    CL_PPR_AIN_004 --> CL_SHR_CFG_003
    CL_PPR_AIN_004 --> CL_SHR_DOM_002
    CL_PPR_AIN_004 --> CL_SHR_DOM_003
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_AOU_003
    CL_PPR_AOU_001 --> CL_PPR_AOU_004
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_AOU_004
    CL_PPR_AOU_001 --> CL_PPR_DOM_007
    CL_PPR_AOU_001 --> CL_PPR_DOM_008
    CL_PPR_AOU_001 --> CL_PPR_DOM_009
    CL_PPR_AOU_001 --> CL_PPR_DOM_010
    CL_PPR_AOU_001 --> CL_PPR_POU_001
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_001
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_002
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_003
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_004
    CL_PPR_AOU_001 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_AOU_001 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_AOU_001 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_AOU_001 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_AOU_002 --> CL_PPR_DOM_019
    CL_PPR_AOU_002 --> CL_PPR_POU_002
    CL_PPR_AOU_002 --> CL_SHR_CFG_003
    CL_PPR_AOU_003 --> CL_PPR_AOU_004
    CL_PPR_AOU_003 -.->|"table"| CL_PPR_AOU_004
    CL_PPR_AOU_003 --> CL_PPR_DOM_009
    CL_PPR_AOU_003 --> CL_PPR_DOM_010
    CL_PPR_AOU_003 --> CL_PPR_DOM_019
    CL_PPR_AOU_003 --> CL_PPR_POU_003
    CL_PPR_AOU_003 -.->|"table"| CL_PPR_SQL_001
    CL_PPR_AOU_003 -.->|"table"| CL_PPR_SQL_002
    CL_PPR_AOU_003 -.->|"table"| CL_PPR_SQL_003
    CL_PPR_AOU_003 -.->|"table"| CL_PPR_SQL_004
    CL_PPR_AOU_003 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_AOU_003 --> CL_SHR_DOM_001
    CL_PPR_AOU_003 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_AOU_003 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_AOU_003 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_AOU_004 --> CL_PPR_DOM_004
    CL_PPR_AOU_004 --> CL_PPR_DOM_009
    CL_PPR_AOU_004 --> CL_PPR_DOM_010
    CL_PPR_AOU_004 --> CL_PPR_DOM_012
    CL_PPR_AOU_004 --> CL_PPR_DOM_013
    CL_PPR_AOU_004 --> CL_PPR_DOM_014
    CL_PPR_AOU_004 -.->|"table"| CL_PPR_SQL_001
    CL_PPR_AOU_004 -.->|"table"| CL_PPR_SQL_002
    CL_PPR_AOU_004 -.->|"table"| CL_PPR_SQL_003
    CL_PPR_AOU_004 -.->|"table"| CL_PPR_SQL_004
    CL_PPR_AOU_004 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_AOU_004 --> CL_SHR_DOM_001
    CL_PPR_AOU_004 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_AOU_004 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_AOU_004 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_AOU_005 --> CL_PPR_POU_004
    CL_PPR_AOU_005 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_API_001 --> CL_PPR_MDL_001
    CL_PPR_API_001 --> CL_SHR_API_001
    CL_PPR_APP_001 --> CL_PPR_DOM_007
    CL_PPR_APP_001 --> CL_PPR_DOM_008
    CL_PPR_APP_001 --> CL_PPR_DOM_009
    CL_PPR_APP_001 --> CL_PPR_DOM_010
    CL_PPR_APP_001 --> CL_PPR_DOM_018
    CL_PPR_APP_001 --> CL_PPR_DOM_019
    CL_PPR_APP_001 --> CL_PPR_DOM_020
    CL_PPR_APP_001 --> CL_PPR_PIN_001
    CL_PPR_APP_001 --> CL_PPR_POU_001
    CL_PPR_APP_001 --> CL_PPR_POU_002
    CL_PPR_APP_001 --> CL_PPR_POU_003
    CL_PPR_APP_002 --> CL_PPR_DOM_019
    CL_PPR_APP_002 --> CL_PPR_PIN_002
    CL_PPR_APP_002 --> CL_PPR_POU_002
    CL_PPR_APP_002 --> CL_PPR_POU_003
    CL_PPR_APP_002 --> CL_SHR_CFG_003
    CL_PPR_APP_002 --> CL_SHR_DOM_002
    CL_PPR_APP_002 --> CL_SHR_DOM_003
    CL_PPR_APP_003 --> CL_PPR_PIN_003
    CL_PPR_APP_003 --> CL_PPR_POU_004
    CL_PPR_APP_003 --> CL_SHR_DOM_002
    CL_PPR_APP_003 --> CL_SHR_DOM_003
    CL_PPR_APP_004 --> CL_PPR_DOM_019
    CL_PPR_APP_004 --> CL_PPR_PIN_004
    CL_PPR_APP_004 --> CL_PPR_POU_002
    CL_PPR_APP_004 --> CL_PPR_POU_003
    CL_PPR_APP_004 --> CL_SHR_CFG_003
    CL_PPR_APP_004 --> CL_SHR_DOM_001
    CL_PPR_CFG_001 --> CL_PPR_DOM_004
    CL_PPR_CFG_001 --> CL_PPR_DOM_005
    CL_PPR_CFG_001 --> CL_PPR_DOM_006
    CL_PPR_CFG_001 --> CL_PPR_DOM_017
    CL_PPR_CFG_001 --> CL_PPR_DOM_018
    CL_PPR_CMP_001 --> CL_PPR_CMP_002
    CL_PPR_CMP_001 --> CL_PPR_HOK_001
    CL_PPR_CMP_001 --> CL_PPR_MDL_001
    CL_PPR_CMP_002 --> CL_PPR_MDL_001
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
    CL_PPR_DOM_011 --> CL_PPR_DOM_021
    CL_PPR_DOM_016 --> CL_PPR_DOM_012
    CL_PPR_DOM_016 --> CL_PPR_DOM_013
    CL_PPR_DOM_016 --> CL_PPR_DOM_014
    CL_PPR_DOM_016 --> CL_PPR_DOM_015
    CL_PPR_DOM_017 --> CL_PPR_DOM_004
    CL_PPR_DOM_017 --> CL_PPR_DOM_013
    CL_PPR_DOM_017 --> CL_PPR_DOM_014
    CL_PPR_DOM_017 --> CL_PPR_DOM_015
    CL_PPR_DOM_018 --> CL_PPR_DOM_010
    CL_PPR_HOK_001 --> CL_PPR_API_001
    CL_PPR_HOK_001 --> CL_PPR_MDL_001
    CL_PPR_PIN_001 --> CL_PPR_DOM_009
    CL_PPR_PIN_001 --> CL_PPR_DOM_010
    CL_PPR_PIN_001 --> CL_PPR_DOM_020
    CL_PPR_PIN_004 --> CL_SHR_DOM_001
    CL_PPR_POU_001 --> CL_PPR_DOM_009
    CL_PPR_POU_001 --> CL_PPR_DOM_010
    CL_PPR_POU_002 --> CL_PPR_DOM_019
    CL_PPR_POU_003 --> CL_PPR_DOM_009
    CL_PPR_POU_003 --> CL_PPR_DOM_010
    CL_PPR_POU_003 --> CL_PPR_DOM_019
    CL_PPR_POU_003 --> CL_SHR_DOM_001
    CL_PPR_SQL_001 -.->|"table"| CL_PPR_SQL_002
    CL_PPR_SQL_001 -.->|"table"| CL_PPR_SQL_003
    CL_PPR_SQL_001 -.->|"table"| CL_PPR_SQL_004
    CL_PPR_SQL_001 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_SQL_001 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_SQL_001 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_SQL_001 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_SQL_001 -.->|"table"| CL_TRE_SQL_002
    CL_PPR_SQL_002 --> CL_PPR_SQL_001
    CL_PPR_SQL_002 -.->|"table"| CL_PPR_SQL_003
    CL_PPR_SQL_002 -.->|"table"| CL_PPR_SQL_004
    CL_PPR_SQL_002 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_SQL_002 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_SQL_002 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_SQL_002 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_SQL_002 -.->|"table"| CL_TRE_SQL_002
    CL_PPR_SQL_003 --> CL_PPR_SQL_002
    CL_PPR_SQL_003 -.->|"table"| CL_PPR_SQL_004
    CL_PPR_SQL_003 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_SQL_003 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_SQL_003 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_SQL_003 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_SQL_004 --> CL_PPR_SQL_003
    CL_PPR_SQL_004 -.->|"table"| CL_PPR_SQL_005
    CL_PPR_SQL_004 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_SQL_004 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_SQL_004 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_SQL_005 --> CL_PPR_SQL_004
    CL_PPR_SQL_005 -.->|"table"| CL_TRE_AOU_001
    CL_PPR_SQL_005 -.->|"table"| CL_TRE_AOU_003
    CL_PPR_SQL_005 -.->|"table"| CL_TRE_AOU_005
    CL_PPR_SQL_005 --> CL_TRE_SQL_001
    CL_PPR_SQL_005 -.->|"table"| CL_TRE_SQL_001
    CL_PPR_SQL_005 -.->|"table"| CL_TRE_SQL_002
    CL_SHR_AIN_001 --> CL_SHR_DOM_002
    CL_SHR_AIN_001 --> CL_SHR_DOM_003
    CL_SHR_AIN_002 --> CL_SHR_AIN_003
    CL_SHR_AIN_002 -.->|"endpoint"| CL_SHR_API_001
    CL_SHR_AIN_002 --> CL_SHR_CFG_003
    CL_SHR_API_001 --> CL_SHR_MDL_001
    CL_SHR_CFG_004 --> CL_SHR_CMP_001
    CL_SHR_CMP_001 --> CL_FLT_CMP_001
    CL_SHR_CMP_001 --> CL_ING_CMP_001
    CL_SHR_CMP_001 --> CL_LNS_CMP_001
    CL_SHR_CMP_001 --> CL_LNS_CMP_003
    CL_SHR_CMP_001 --> CL_LNS_CMP_004
    CL_SHR_CMP_001 --> CL_PPR_CMP_001
    CL_SHR_CMP_001 --> CL_PPR_MDL_001
    CL_SHR_CMP_001 --> CL_SHR_CMP_002
    CL_SHR_CMP_001 --> CL_SHR_CMP_003
    CL_SHR_CMP_001 --> CL_SHR_CMP_004
    CL_SHR_CMP_001 --> CL_SHR_HOK_001
    CL_SHR_CMP_001 --> CL_SHR_HOK_002
    CL_SHR_CMP_001 --> CL_SHR_HOK_003
    CL_SHR_CMP_001 --> CL_SHR_MDL_003
    CL_SHR_CMP_001 --> CL_TRE_CMP_001
    CL_SHR_CMP_001 --> CL_TRE_CMP_005
    CL_SHR_CMP_001 --> CL_TRE_CMP_006
    CL_SHR_CMP_001 --> CL_TRE_MDL_001
    CL_SHR_CMP_002 --> CL_SHR_MDL_002
    CL_SHR_CMP_002 --> CL_SHR_MDL_003
    CL_SHR_CMP_003 --> CL_SHR_MDL_001
    CL_SHR_DOM_003 --> CL_SHR_DOM_002
    CL_SHR_DOM_004 --> CL_SHR_DOM_002
    CL_SHR_DOM_004 --> CL_SHR_DOM_003
    CL_SHR_HOK_001 --> CL_SHR_API_001
    CL_SHR_HOK_001 --> CL_SHR_MDL_001
    CL_SHR_HOK_002 --> CL_LNS_MDL_001
    CL_SHR_HOK_002 --> CL_PPR_MDL_001
    CL_SHR_HOK_002 --> CL_SHR_MDL_002
    CL_SHR_HOK_002 --> CL_TRE_MDL_001
    CL_SHR_MDL_002 --> CL_LNS_MDL_001
    CL_SHR_MDL_002 --> CL_PPR_MDL_001
    CL_SHR_MDL_002 --> CL_TRE_MDL_001
    CL_SHR_MDL_003 --> CL_SHR_MDL_002
    CL_TRE_AIN_001 --> CL_TRE_DOM_004
    CL_TRE_AIN_002 --> CL_SHR_DOM_001
    CL_TRE_AIN_002 --> CL_TRE_AIN_001
    CL_TRE_AIN_002 -.->|"endpoint"| CL_TRE_API_001
    CL_TRE_AIN_002 --> CL_TRE_DOM_006
    CL_TRE_AIN_002 --> CL_TRE_PIN_001
    CL_TRE_AIN_003 --> CL_TRE_DOM_011
    CL_TRE_AIN_004 --> CL_SHR_DOM_001
    CL_TRE_AIN_004 --> CL_TRE_AIN_003
    CL_TRE_AIN_004 -.->|"endpoint"| CL_TRE_API_001
    CL_TRE_AIN_004 --> CL_TRE_PIN_002
    CL_TRE_AIN_005 --> CL_TRE_DOM_012
    CL_TRE_AIN_006 --> CL_SHR_DOM_001
    CL_TRE_AIN_006 --> CL_TRE_AIN_005
    CL_TRE_AIN_006 -.->|"endpoint"| CL_TRE_API_001
    CL_TRE_AIN_006 --> CL_TRE_PIN_003
    CL_TRE_AOU_001 --> CL_PPR_DOM_004
    CL_TRE_AOU_001 --> CL_PPR_DOM_013
    CL_TRE_AOU_001 --> CL_PPR_DOM_014
    CL_TRE_AOU_001 --> CL_SHR_DOM_001
    CL_TRE_AOU_001 -.->|"table"| CL_TRE_AOU_003
    CL_TRE_AOU_001 -.->|"table"| CL_TRE_AOU_005
    CL_TRE_AOU_001 --> CL_TRE_DOM_002
    CL_TRE_AOU_001 --> CL_TRE_DOM_003
    CL_TRE_AOU_001 --> CL_TRE_DOM_006
    CL_TRE_AOU_001 --> CL_TRE_DOM_007
    CL_TRE_AOU_001 --> CL_TRE_DOM_008
    CL_TRE_AOU_001 --> CL_TRE_POU_001
    CL_TRE_AOU_001 -.->|"table"| CL_TRE_SQL_001
    CL_TRE_AOU_001 -.->|"table"| CL_TRE_SQL_002
    CL_TRE_AOU_002 --> CL_TRE_DOM_004
    CL_TRE_AOU_002 --> CL_TRE_DOM_006
    CL_TRE_AOU_002 --> CL_TRE_POU_002
    CL_TRE_AOU_003 --> CL_PPR_DOM_004
    CL_TRE_AOU_003 --> CL_PPR_DOM_014
    CL_TRE_AOU_003 --> CL_SHR_DOM_001
    CL_TRE_AOU_003 -.->|"table"| CL_TRE_AOU_005
    CL_TRE_AOU_003 --> CL_TRE_DOM_011
    CL_TRE_AOU_003 --> CL_TRE_POU_003
    CL_TRE_AOU_003 -.->|"table"| CL_TRE_SQL_001
    CL_TRE_AOU_003 -.->|"table"| CL_TRE_SQL_002
    CL_TRE_AOU_004 --> CL_TRE_DOM_011
    CL_TRE_AOU_004 --> CL_TRE_POU_004
    CL_TRE_AOU_005 --> CL_PPR_DOM_004
    CL_TRE_AOU_005 --> CL_PPR_DOM_014
    CL_TRE_AOU_005 --> CL_SHR_DOM_001
    CL_TRE_AOU_005 --> CL_TRE_DOM_007
    CL_TRE_AOU_005 --> CL_TRE_DOM_012
    CL_TRE_AOU_005 --> CL_TRE_POU_005
    CL_TRE_AOU_005 -.->|"table"| CL_TRE_SQL_001
    CL_TRE_AOU_005 -.->|"table"| CL_TRE_SQL_002
    CL_TRE_API_001 --> CL_SHR_API_001
    CL_TRE_API_001 --> CL_TRE_MDL_001
    CL_TRE_APP_001 --> CL_SHR_DOM_001
    CL_TRE_APP_001 --> CL_SHR_DOM_002
    CL_TRE_APP_001 --> CL_SHR_DOM_003
    CL_TRE_APP_001 --> CL_TRE_DOM_004
    CL_TRE_APP_001 --> CL_TRE_DOM_005
    CL_TRE_APP_001 --> CL_TRE_DOM_006
    CL_TRE_APP_001 --> CL_TRE_DOM_010
    CL_TRE_APP_001 --> CL_TRE_PIN_001
    CL_TRE_APP_001 --> CL_TRE_POU_001
    CL_TRE_APP_001 --> CL_TRE_POU_002
    CL_TRE_APP_002 --> CL_SHR_DOM_001
    CL_TRE_APP_002 --> CL_SHR_DOM_002
    CL_TRE_APP_002 --> CL_SHR_DOM_003
    CL_TRE_APP_002 --> CL_TRE_DOM_011
    CL_TRE_APP_002 --> CL_TRE_PIN_002
    CL_TRE_APP_002 --> CL_TRE_POU_003
    CL_TRE_APP_002 --> CL_TRE_POU_004
    CL_TRE_APP_003 --> CL_SHR_DOM_001
    CL_TRE_APP_003 --> CL_SHR_DOM_002
    CL_TRE_APP_003 --> CL_SHR_DOM_003
    CL_TRE_APP_003 --> CL_TRE_DOM_012
    CL_TRE_APP_003 --> CL_TRE_PIN_003
    CL_TRE_APP_003 --> CL_TRE_POU_005
    CL_TRE_CFG_001 --> CL_TRE_DOM_005
    CL_TRE_CFG_001 --> CL_TRE_DOM_010
    CL_TRE_CMP_001 --> CL_PPR_MDL_001
    CL_TRE_CMP_001 --> CL_TRE_CMP_002
    CL_TRE_CMP_001 --> CL_TRE_CMP_003
    CL_TRE_CMP_001 --> CL_TRE_CMP_004
    CL_TRE_CMP_001 --> CL_TRE_HOK_001
    CL_TRE_CMP_001 --> CL_TRE_HOK_002
    CL_TRE_CMP_001 --> CL_TRE_MDL_001
    CL_TRE_CMP_002 --> CL_TRE_MDL_001
    CL_TRE_CMP_003 --> CL_PPR_MDL_001
    CL_TRE_CMP_003 --> CL_TRE_MDL_001
    CL_TRE_CMP_004 --> CL_TRE_MDL_001
    CL_TRE_CMP_005 --> CL_TRE_HOK_003
    CL_TRE_CMP_005 --> CL_TRE_MDL_001
    CL_TRE_CMP_006 --> CL_TRE_HOK_004
    CL_TRE_DOM_002 --> CL_TRE_DOM_007
    CL_TRE_DOM_003 --> CL_PPR_DOM_004
    CL_TRE_DOM_003 --> CL_PPR_DOM_013
    CL_TRE_DOM_003 --> CL_PPR_DOM_014
    CL_TRE_DOM_004 --> CL_PPR_DOM_004
    CL_TRE_DOM_004 --> CL_PPR_DOM_013
    CL_TRE_DOM_004 --> CL_PPR_DOM_014
    CL_TRE_DOM_004 --> CL_TRE_DOM_001
    CL_TRE_DOM_004 --> CL_TRE_DOM_006
    CL_TRE_DOM_004 --> CL_TRE_DOM_007
    CL_TRE_DOM_005 --> CL_PPR_DOM_014
    CL_TRE_DOM_005 --> CL_TRE_DOM_001
    CL_TRE_DOM_005 --> CL_TRE_DOM_002
    CL_TRE_DOM_005 --> CL_TRE_DOM_003
    CL_TRE_DOM_005 --> CL_TRE_DOM_004
    CL_TRE_DOM_005 --> CL_TRE_DOM_006
    CL_TRE_DOM_005 --> CL_TRE_DOM_009
    CL_TRE_DOM_010 --> CL_TRE_DOM_004
    CL_TRE_DOM_011 --> CL_PPR_DOM_004
    CL_TRE_DOM_011 --> CL_PPR_DOM_014
    CL_TRE_DOM_012 --> CL_PPR_DOM_004
    CL_TRE_DOM_012 --> CL_PPR_DOM_014
    CL_TRE_DOM_012 --> CL_TRE_DOM_007
    CL_TRE_HOK_001 --> CL_PPR_MDL_001
    CL_TRE_HOK_001 --> CL_TRE_API_001
    CL_TRE_HOK_001 --> CL_TRE_MDL_001
    CL_TRE_HOK_002 --> CL_TRE_MDL_001
    CL_TRE_HOK_003 --> CL_TRE_API_001
    CL_TRE_HOK_003 --> CL_TRE_MDL_001
    CL_TRE_HOK_004 --> CL_TRE_API_001
    CL_TRE_HOK_004 --> CL_TRE_MDL_001
    CL_TRE_MDL_001 --> CL_PPR_MDL_001
    CL_TRE_PIN_001 --> CL_SHR_DOM_001
    CL_TRE_PIN_001 --> CL_TRE_DOM_004
    CL_TRE_PIN_001 --> CL_TRE_DOM_006
    CL_TRE_PIN_002 --> CL_SHR_DOM_001
    CL_TRE_PIN_002 --> CL_TRE_DOM_011
    CL_TRE_PIN_003 --> CL_SHR_DOM_001
    CL_TRE_PIN_003 --> CL_TRE_DOM_012
    CL_TRE_POU_001 --> CL_SHR_DOM_001
    CL_TRE_POU_001 --> CL_TRE_DOM_002
    CL_TRE_POU_001 --> CL_TRE_DOM_003
    CL_TRE_POU_001 --> CL_TRE_DOM_006
    CL_TRE_POU_002 --> CL_TRE_DOM_004
    CL_TRE_POU_002 --> CL_TRE_DOM_006
    CL_TRE_POU_003 --> CL_SHR_DOM_001
    CL_TRE_POU_003 --> CL_TRE_DOM_011
    CL_TRE_POU_004 --> CL_TRE_DOM_011
    CL_TRE_POU_005 --> CL_SHR_DOM_001
    CL_TRE_POU_005 --> CL_TRE_DOM_012
    CL_TRE_SQL_001 --> CL_PPR_SQL_001
    CL_TRE_SQL_001 -.->|"table"| CL_TRE_SQL_002
    CL_TRE_SQL_002 --> CL_TRE_SQL_001
```

## 3. 고영향도(High Fan-In) 핵심 모듈 및 폭발 반경

| Component ID | Feature / Layer | 직속 역참조 (`used_by`) | 크로스스택 링크 | 연관 테스트 |
| --- | --- | --- | --- | --- |
| `CL-SHR-DOM-001` | `shared/domain` | `53` | `0` | `7` |
| `CL-SHR-DOM-002` | `shared/domain` | `35` | `0` | `9` |
| `CL-SHR-DOM-003` | `shared/domain` | `35` | `0` | `9` |
| `CL-PPR-DOM-014` | `paper/domain` | `28` | `0` | `10` |
| `CL-PPR-DOM-012` | `paper/domain` | `26` | `0` | `9` |
| `CL-SHR-CFG-003` | `shared/config` | `26` | `0` | `5` |
| `CL-LNS-DOM-004` | `lens/domain` | `25` | `0` | `2` |
| `CL-PPR-DOM-004` | `paper/domain` | `24` | `0` | `10` |
| `CL-PPR-DOM-011` | `paper/domain` | `18` | `0` | `4` |
| `CL-PPR-MDL-001` | `paper/model` | `16` | `0` | `1` |
| `CL-LNS-DOM-001` | `lens/domain` | `15` | `0` | `2` |
| `CL-LNS-DOM-011` | `lens/domain` | `13` | `0` | `0` |
| `CL-PPR-DOM-010` | `paper/domain` | `13` | `0` | `1` |
| `CL-PPR-DOM-013` | `paper/domain` | `13` | `0` | `8` |
| `CL-TRE-MDL-001` | `dependencytree/model` | `13` | `0` | `1` |
