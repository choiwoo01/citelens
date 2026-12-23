# CiteLens Agent-First OOP Patterns Catalog & ArchUnit Blueprint

본 문서는 `docs/프로젝트기획.md`의 요구사항(`FR-101`~`FR-502`)을 **AI 에이전트가 파일 단위로 안전하게 찾고, 수정하고, 테스트할 수 있는 객체지향 구조**로 매핑한 기준선이다.

---

## 1. 요구사항별 권장 OOP 패턴 매핑

| 요구사항 | Bounded Context | 권장 Agent-First OOP 패턴 | 핵심 설계 제약 |
| --- | --- | --- | --- |
| **`FR-101`** 고급 필터 검색 | `paper` | Immutable `PaperFilterCriteria` `record` + **`KeysetCursor`** Value Object + `PaperSearchQueryPort` (CQRS Read Port) | 동적 검색 SQL은 `adapter/out/persistence`에만 격리, `ILIKE`·깊은 `OFFSET` 대신 `GIN(pg_trgm/tsvector)` + 커서 페이징 강제 (`EXP-01`) |
| **`FR-102`** 정규화 적재·병합 | `paper` / `ingestion` | Value Objects (`Doi`, `ArxivId`, `CanonicalPaperId`) + Strategy (`ExternalIdNormalizer`) + **`BulkPaperUpsertPort`** | `10.48550/arxiv.*` 강등 규칙을 값 객체에서 강제하고, DB 적재는 JDBC Batch/`COPY` + 멱등 `ON CONFLICT` Upsert 사용 (`EXP-06`) |
| **`FR-201~203`** 필터 어시스트·완화 | `filterassist` | **`sealed interface FilterAstNode`** + **`FilterAstValidator`** + **`DryRunCountStrategy`** (`ExactCountStrategy` \| `CappedApproxCountStrategy`) + **`NormalizedFilterHash`** + Pure Pipeline (`List<RelaxationStep>`) + Fallback Strategy | 트리 깊이·`OR`/`IN` 분기 상한으로 인젝션/폭발 차단, Dry-Run `statement_timeout`·정규화 해시 캐시(스탬피드 방어) 적용 (`EXP-02`, `ADR-006`) |
| **`FR-301~302`** 의존성 트리 | `dependencytree` | Bounded Value Objects (`HopDepth`, `EdgeWeight`) + Strategy (`EdgeScoringPolicy`) + Pure Transformers (`CycleEliminator`, `ReadingOrderProjector`) | DB `WITH RECURSIVE ... CYCLE` 1차 차단 + 도메인 전순서 2차 정제, Spring/DB 의존성 0개 유지 (`EXP-03`) |
| **`FR-401~402`** 저자 관점·근거 검증 | `lens` | `sealed interface VerificationStatus` (`Verified \| OmittedUnverified`) + **`PromptVersion`** Value Object + Pipeline (`QuoteNormalizer`, `SentenceAnchorMatcher`) | LLM 출력 원문을 신뢰하지 않고 `EvidenceVerifier`가 서버 원문 문장으로 교체, `schema_version`·`prompt_version`·`model_name` 동시 추적 (`EXP-05`) |
| **`FR-501`** Rate Limit·예산 제어 | `ingestion` | Anti-Corruption Layer (`PaperMetadataPort` + Batch Coalescing) + Adapter Decorator (`RateLimitedMetadataAdapter`) | 단건 N+1 금지, OpenAlex/S2/arXiv 프로토콜 차이를 `adapter/out/external` 내부에서 완전 차폐 (`EXP-06`) |
| **`FR-502`** 비동기 중복 방지·상태 | `analysisjob` | Explicit State Machine (`AnalysisJob.claimLease`, `markDone`, `scheduleRetry`, `moveToDlq`) + **`PromptVersion`** + Injected `Clock` | `Instant.now()` 직접 호출 금지, Short-Lock/Lease 전이 및 `(paper_id, target_mode, schema_version, prompt_version)` 유일성 캡슐화 (`ADR-003`, `ADR-004`) |

---

## 2. Java 21 `record` + `sealed interface` 예시 (에이전트 친화형)

```java
/*
 * @citelens-id: CL-TRE-DOM-001
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 선행 의존성 간선 가중치(0.0~1.0) 불변 값 객체
 * @citelens-reqs: FR-301, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

public record EdgeWeight(double value) implements Comparable<EdgeWeight> {
    public EdgeWeight {
        if (Double.isNaN(value) || value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException("EdgeWeight must be in [0.0, 1.0], got: " + value);
        }
    }

    @Override
    public int compareTo(EdgeWeight other) {
        return Double.compare(this.value, other.value);
    }
}
```

---

## 3. `v1.0` 착수 시 추가할 `ArchUnit` 이중 봉인 블루프린트

Python 정적 검증기(`validate_code_rules.py`)와 별도로, `backend/src/test/java/com/citelens/architecture/ArchitectureFitnessTest.java`에 아래 `ArchUnit` 테스트를 배치하여 Gradle 빌드/CI 단계에서도 구조 위반을 컴파일·테스트 실패로 이중 차단한다.

```java
@AnalyzeClasses(packages = "com.citelens", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureFitnessTest {

    @ArchTest
    static final ArchRule domainMustBePureJava =
        classes().that().resideInAPackage("..domain..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "com.citelens..domain..");

    @ArchTest
    static final ArchRule noFieldInjection =
        noFields().should().beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired");

    @ArchTest
    static final ArchRule applicationMustNotDependOnAdapters =
        noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..");

    @ArchTest
    static final ArchRule slicesShouldBeEncapsulated =
        slices().matching("com.citelens.(*)..")
            .should().notDependOnEachOther(); // shared·port.in 예외 허용 커스터마이징
}
```

---

## 4. Human-First vs Agent-First 설계 대비

| 항목 | Human-First 관행 (지양) | Agent-First 표준 (CiteLens 강제) |
| --- | --- | --- |
| 파일 수·크기 | "파일 많아지기 싫다" → 800줄 God Service | **1 UseCase = 1 Handler**, Java ≤ 250줄 / TS ≤ 220줄 |
| 데이터 모델 | Lombok `@Data` 가변 DTO·엔티티 겸용 | 불변 `record` + Persistence Entity 명시 분리 |
| 매핑 | `BeanUtils.copyProperties` / MapStruct 암묵 마법 | 컴파일타임 검증 가능한 명시적 `Mapper` 메서드 |
| 코드 탐색 | 전역 grep + 감(intuition) 의존 | `@citelens-*` 헤더 + `INDEX.json` + `query_index.py --impact` |
| 문서화 | 코드 완성 후 나중에 위키 작성(즉시 진부화) | 코드와 동일 턴에 문서 카드 갱신 + `AUTO-INDEX` 양방향 자동 주입 |
