---
feature: filterassist
code: FLT
reqs: [FR-201, FR-202, FR-203, NFR-01, NFR-04, NFR-05]
db_tables: [papers]
---

# Feature: `filterassist` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 사용자의 자연어 연구 질문을 3종 구조화 필터 프리셋(`FOUNDATIONAL_LINEAGE`, `RECENT_MOMENTUM`, `PRACTICAL_IMPLEMENTATION`)으로 변환하고, `statement_timeout` 가드와 정규화 해시 Redis 캐시 기반 고속 Dry-Run(예외 프리프린트·철회 건수 포함) 및 과소 결과(2건 미만) 3단계 자동 완화를 소유한다.

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- `PresetType`, `CountMode`, `FilterPresetAst`(화이트리스트 정제), `RelaxationEvent`, `FilterAssistPreview`, `NormalizedFilterHash`(SHA-256 순서 불변), `RuleBasedPresetFallback`, `AutoRelaxationEngine`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** `PreviewFilterPresetsUseCase`
- **Outbound Ports (`port-out`):** `FilterPresetLlmPort`, `FilterDryRunPort`, `FilterAssistCachePort`

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`
- 타 Feature 참조: `paper.domain.*`, `shared.*` (프론트엔드는 `paper/model/paperTypes`, `shared/api/httpClient`)

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables (Read-Only):** `papers`
- **REST Endpoints:** `POST /api/v1/filter-assist/preview`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-201` | 구현 완료 (`v1.1`) | `CL-FLT-DOM-001`, `CL-FLT-DOM-003`, `CL-FLT-DOM-007`, `CL-FLT-AOU-001`, `CL-FLT-APP-001`, `CL-FLT-AIN-002`, `CL-FLT-CMP-001` |
| `FR-202` | 구현 완료 (`v1.1`) | `CL-FLT-DOM-002`, `CL-FLT-DOM-005`, `CL-FLT-DOM-006`, `CL-FLT-AOU-002`, `CL-FLT-AOU-003`, `CL-FLT-CMP-001` |
| `FR-203` | 구현 완료 (`v1.1`) | `CL-FLT-DOM-004`, `CL-FLT-DOM-008`, `CL-FLT-APP-001`, `CL-FLT-CMP-001` |
