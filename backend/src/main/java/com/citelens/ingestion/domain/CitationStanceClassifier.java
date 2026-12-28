/*
 * @citelens-id: CL-ING-DOM-004
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: Semantic Scholar intents 및 인용 문맥 어휘 신호 기반 지지·반박·언급 결정론적 분류기
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-004.md
 * @citelens-depends-on: CL-TRE-DOM-007, CL-TRE-DOM-008
 */
package com.citelens.ingestion.domain;

import com.citelens.dependencytree.domain.CitationContextSnippet;
import com.citelens.dependencytree.domain.CitationStance;
import java.util.List;
import java.util.Locale;

public class CitationStanceClassifier {
    private static final List<String> CONTRASTING_CUES = List.of(
            "however", "unlike", "outperform", "contradict", "fail to", "fails to",
            "limitation", "drawback", "in contrast", "whereas", "suffer from", "inferior"
    );
    private static final List<String> SUPPORTING_CUES = List.of(
            "confirm", "consistent with", "extend", "build upon", "builds on",
            "adopt", "follow", "reproduce", "validate", "support", "inspired by"
    );

    public ClassifiedCitation classify(List<String> intents, List<String> rawContexts) {
        List<String> bounded = CitationContextSnippet.truncateSnippets(rawContexts);
        String intentType = resolveIntentType(intents);
        CitationStance stance = resolveStance(bounded);
        return new ClassifiedCitation(stance, intentType, bounded);
    }

    private String resolveIntentType(List<String> intents) {
        if (intents == null || intents.isEmpty()) {
            return "UNKNOWN";
        }
        boolean hasResult = false;
        boolean hasBackground = false;
        for (String intent : intents) {
            if (intent == null) {
                continue;
            }
            String norm = intent.trim().toLowerCase(Locale.ROOT);
            if ("methodology".equals(norm)) {
                return "METHODOLOGY";
            }
            if ("result".equals(norm)) {
                hasResult = true;
            } else if ("background".equals(norm)) {
                hasBackground = true;
            }
        }
        if (hasResult) {
            return "RESULT";
        }
        return hasBackground ? "BACKGROUND" : "UNKNOWN";
    }

    private CitationStance resolveStance(List<String> boundedContexts) {
        if (boundedContexts.isEmpty()) {
            return CitationStance.UNCLASSIFIED;
        }
        String joined = String.join(" ", boundedContexts).toLowerCase(Locale.ROOT);
        for (String cue : CONTRASTING_CUES) {
            if (joined.contains(cue)) {
                return CitationStance.CONTRASTING;
            }
        }
        for (String cue : SUPPORTING_CUES) {
            if (joined.contains(cue)) {
                return CitationStance.SUPPORTING;
            }
        }
        return CitationStance.MENTIONING;
    }

    public record ClassifiedCitation(
            CitationStance stance,
            String intentType,
            List<String> boundedContexts
    ) {
        public ClassifiedCitation {
            stance = stance == null ? CitationStance.UNCLASSIFIED : stance;
            intentType = intentType == null ? "UNKNOWN" : intentType;
            boundedContexts = boundedContexts == null ? List.of() : List.copyOf(boundedContexts);
        }
    }
}
