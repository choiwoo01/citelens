/*
 * @citelens-id: CL-LNS-DOM-004
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: 5축 저자 관점 분석 결과 불변 도메인 모델
 * @citelens-reqs: FR-401, FR-402, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-004.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-SHR-DOM-001, CL-SHR-DOM-004
 */
package com.citelens.lens.domain;

import com.citelens.shared.domain.PaperId;
import com.citelens.shared.domain.SsrfUrlPolicy;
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

    public record Evidence(
            String sectionTitle,
            String sentenceId,
            String verbatimQuote,
            double matchScore,
            String contextBefore,
            String contextAfter,
            String oaSourceUrl
    ) {
        public static final int MAX_QUOTE_CHARS = 600;
        public static final int MAX_CONTEXT_CHARS = 300;
        public static final int MAX_TOTAL_CHARS = 1_200;

        public Evidence {
            verbatimQuote = capText(verbatimQuote, MAX_QUOTE_CHARS);
            contextBefore = capOptional(contextBefore, MAX_CONTEXT_CHARS);
            contextAfter = capOptional(contextAfter, MAX_CONTEXT_CHARS);
            int remaining = MAX_TOTAL_CHARS - (verbatimQuote == null ? 0 : verbatimQuote.length());
            if (contextBefore != null && contextBefore.length() > remaining) {
                contextBefore = capOptional(contextBefore, remaining);
            }
            remaining -= (contextBefore == null ? 0 : contextBefore.length());
            if (contextAfter != null && contextAfter.length() > remaining) {
                contextAfter = capOptional(contextAfter, remaining);
            }
            oaSourceUrl = SsrfUrlPolicy.sanitizeDisplayHttpUrl(oaSourceUrl);
        }

        public Evidence(String sectionTitle, String sentenceId, String verbatimQuote, double matchScore) {
            this(sectionTitle, sentenceId, verbatimQuote, matchScore, null, null, null);
        }

        private static String capText(String raw, int maxChars) {
            if (raw == null) {
                return "";
            }
            return safeSubstring(raw.trim(), maxChars).trim();
        }

        private static String capOptional(String raw, int maxChars) {
            if (raw == null || maxChars <= 0) {
                return null;
            }
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                return null;
            }
            String capped = safeSubstring(trimmed, maxChars).trim();
            return capped.isEmpty() ? null : capped;
        }

        private static String safeSubstring(String text, int maxChars) {
            if (maxChars <= 0) {
                return "";
            }
            if (text.length() <= maxChars) {
                return text;
            }
            int end = maxChars;
            if (Character.isHighSurrogate(text.charAt(end - 1))) {
                end--;
            }
            return end <= 0 ? "" : text.substring(0, end);
        }
    }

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
