/*
 * @citelens-id: CL-LNS-DOM-004
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: 5축 저자 관점 분석 결과 불변 도메인 모델
 * @citelens-reqs: FR-401, FR-402, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-004.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-SHR-DOM-001
 */
package com.citelens.lens.domain;

import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record PaperLens(
        PaperId paperId,
        String sourceMode,
        int schemaVersion,
        PromptVersion promptVersion,
        String modelName,
        Map<LensAxisType, AxisContent> axes,
        List<String> omittedAxes,
        int promptTokens,
        int completionTokens,
        Instant createdAt
) {
    public PaperLens {
        Objects.requireNonNull(paperId, "paperId must not be null");
        Objects.requireNonNull(promptVersion, "promptVersion must not be null");
        if (!"ABSTRACT_ONLY".equals(sourceMode) && !"FULL_TEXT_VERIFIED".equals(sourceMode)) {
            throw new IllegalArgumentException("Unsupported sourceMode: " + sourceMode);
        }
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be >= 1");
        }
        axes = axes == null ? Map.of() : Map.copyOf(axes);
        omittedAxes = omittedAxes == null ? List.of() : List.copyOf(omittedAxes);
    }

    public record Evidence(String sectionTitle, String sentenceId, String verbatimQuote, double matchScore) {}

    public record AxisContent(
            String status,
            String headline,
            String detail,
            String priorApproach,
            String differentiation,
            String gain,
            String costOrConstraint,
            String boundary,
            String unsolvedPoint,
            List<Evidence> evidence
    ) {
        public AxisContent {
            evidence = evidence == null ? List.of() : List.copyOf(evidence);
        }
    }
}
