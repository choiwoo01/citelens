/*
 * @citelens-id: CL-ING-DOM-004
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: Semantic Scholar intents 및 단어 경계·부정 회피 정규식 기반 지지·반박·언급 결정론적 분류기
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-004.md
 * @citelens-depends-on: CL-TRE-DOM-007, CL-TRE-DOM-008
 */
package com.citelens.ingestion.domain;

import com.citelens.dependencytree.domain.CitationContextSnippet;
import com.citelens.dependencytree.domain.CitationStance;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class CitationStanceClassifier {
    private static final List<Pattern> CONTRASTING_PATTERNS = List.of(
            Pattern.compile("\\bhowever\\b"),
            Pattern.compile("\\bunlike\\b"),
            Pattern.compile("\\boutperform(?:s|ed|ing)?\\b"),
            Pattern.compile("\\bcontradict(?:s|ed|ing)?\\b"),
            Pattern.compile("\\bfails?\\s+to\\b"),
            Pattern.compile("(?<!\\bno\\s)(?<!\\bno\\smajor\\s)(?<!\\bwithout\\s)\\blimitations?\\b"),
            Pattern.compile("(?<!\\bno\\s)(?<!\\bwithout\\s)\\bdrawbacks?\\b"),
            Pattern.compile("\\bin\\s+contrast\\b"),
            Pattern.compile("\\bwhereas\\b"),
            Pattern.compile("\\bsuffers?\\s+from\\b"),
            Pattern.compile("(?<!\\bnon-)(?<!\\bnon\\s)\\binferior\\b")
    );
    private static final List<Pattern> SUPPORTING_PATTERNS = List.of(
            Pattern.compile("(?<!\\bun)\\bconfirm(?:s|ed|ing)?\\b"),
            Pattern.compile("\\bconsistent\\s+with\\b"),
            Pattern.compile("\\bextend(?:s|ed|ing)?\\b"),
            Pattern.compile("\\bbuilds?\\s+(?:upon|on)\\b"),
            Pattern.compile("\\badopt(?:s|ed|ing)?\\b"),
            Pattern.compile("\\bfollow(?:s|ed)?\\s+(?:the|their|this|prior|previous)\\b"),
            Pattern.compile("\\breproduc(?:e|es|ed|ing)\\b"),
            Pattern.compile("\\bvalidat(?:e|es|ed|ing)\\b"),
            Pattern.compile("(?<!\\bun)(?<!\\bnot\\s)\\bsupport(?:s|ed|ing)?\\b"),
            Pattern.compile("\\binspired\\s+by\\b")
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
        boolean hasSupporting = false;
        for (String snippet : boundedContexts) {
            String normalized = snippet.toLowerCase(Locale.ROOT);
            if (matchesAny(CONTRASTING_PATTERNS, normalized)) {
                return CitationStance.CONTRASTING;
            }
            if (matchesAny(SUPPORTING_PATTERNS, normalized)) {
                hasSupporting = true;
            }
        }
        return hasSupporting ? CitationStance.SUPPORTING : CitationStance.MENTIONING;
    }

    private boolean matchesAny(List<Pattern> patterns, String text) {
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) {
                return true;
            }
        }
        return false;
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
