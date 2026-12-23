/*
 * @citelens-id: CL-FLT-DOM-007
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: LLM 장애·429·타임아웃 시 결정론적 3종 프리셋 규칙 기반 폴백 생성기
 * @citelens-reqs: FR-201, NFR-05
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-007.md
 * @citelens-depends-on: CL-FLT-DOM-001, CL-FLT-DOM-003, CL-PPR-DOM-004, CL-PPR-DOM-007
 */
package com.citelens.filterassist.domain;

import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.VenueTier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RuleBasedPresetFallback {
    private static final Pattern ENGLISH_TOKEN = Pattern.compile("[A-Za-z][A-Za-z0-9]{2,}");
    private static final Set<String> STOPWORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "are", "how", "what", "which", "into", "using"
    );
    private static final List<Map.Entry<String, String>> KOREAN_TERM_MAP = List.of(
            Map.entry("검색", "retrieval"),
            Map.entry("증강", "retrieval"),
            Map.entry("rag", "retrieval"),
            Map.entry("인용", "citation"),
            Map.entry("그래프", "citation"),
            Map.entry("추론", "reasoning"),
            Map.entry("에이전트", "reasoning"),
            Map.entry("트랜스포머", "attention"),
            Map.entry("어텐션", "attention"),
            Map.entry("최적화", "quantization"),
            Map.entry("양자화", "quantization"),
            Map.entry("코드", "benchmark"),
            Map.entry("구현", "benchmark"),
            Map.entry("의학", "clinical"),
            Map.entry("임상", "clinical")
    );
    private static final List<String> DEFAULT_CATEGORIES = List.of("cs.AI", "cs.LG", "cs.CL");

    public List<FilterPresetAst> generate(String question) {
        List<String> keywords = extractKeywords(question);
        List<String> categories = inferCategories(question, keywords);
        return List.of(
                new FilterPresetAst(
                        PresetType.FOUNDATIONAL_LINEAGE,
                        "규칙 기반 폴백: 주요 학회·저널의 고인용 선행 핵심 논문을 우선 탐색합니다.",
                        keywords, categories, null, null,
                        List.of(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL),
                        null, 50, PaperSortBy.CITATION_COUNT
                ),
                new FilterPresetAst(
                        PresetType.RECENT_MOMENTUM,
                        "규칙 기반 폴백: 2023년 이후 인용 가속도가 높은 최신 연구 흐름을 탐색합니다.",
                        keywords, categories, 2023, null,
                        List.of(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE),
                        null, 0, PaperSortBy.CITATION_ACCELERATION
                ),
                new FilterPresetAst(
                        PresetType.PRACTICAL_IMPLEMENTATION,
                        "규칙 기반 폴백: 공개 코드가 포함된 실전 재현 중심 논문을 탐색합니다.",
                        keywords, categories, null, null,
                        List.of(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE),
                        Boolean.TRUE, 0, PaperSortBy.INFLUENTIAL_CITATIONS
                )
        );
    }

    private List<String> extractKeywords(String question) {
        if (question == null || question.isBlank()) {
            return List.of();
        }
        String lower = question.toLowerCase(Locale.ROOT);
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        for (Map.Entry<String, String> entry : KOREAN_TERM_MAP) {
            if (lower.contains(entry.getKey())) {
                keywords.add(entry.getValue());
            }
            if (keywords.size() >= FilterPresetAst.MAX_KEYWORDS) {
                return List.copyOf(keywords);
            }
        }
        Matcher matcher = ENGLISH_TOKEN.matcher(question);
        while (matcher.find() && keywords.size() < FilterPresetAst.MAX_KEYWORDS) {
            String token = matcher.group().toLowerCase(Locale.ROOT);
            if (!STOPWORDS.contains(token)) {
                keywords.add(token);
            }
        }
        return new ArrayList<>(keywords);
    }

    private List<String> inferCategories(String question, List<String> keywords) {
        String joined = ((question == null ? "" : question) + " " + String.join(" ", keywords))
                .toLowerCase(Locale.ROOT);
        if (joined.contains("retrieval") || joined.contains("citation") || joined.contains("search")) {
            return List.of("cs.IR", "cs.DB", "cs.CL");
        }
        if (joined.contains("vision") || joined.contains("image")) {
            return List.of("cs.CV", "cs.LG");
        }
        if (joined.contains("robot")) {
            return List.of("cs.RO", "cs.AI");
        }
        if (joined.contains("distributed") || joined.contains("system")) {
            return List.of("cs.DC", "cs.SE");
        }
        return DEFAULT_CATEGORIES;
    }
}
