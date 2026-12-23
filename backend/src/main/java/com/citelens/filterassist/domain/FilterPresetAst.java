/*
 * @citelens-id: CL-FLT-DOM-003
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체
 * @citelens-reqs: FR-201, FR-202, NFR-04
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-003.md
 * @citelens-depends-on: CL-FLT-DOM-001, CL-PPR-DOM-004, CL-PPR-DOM-007
 */
package com.citelens.filterassist.domain;

import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.VenueTier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public record FilterPresetAst(
        PresetType presetType,
        String rationale,
        List<String> keywords,
        List<String> categories,
        Integer yearFrom,
        Integer yearTo,
        List<VenueTier> venueTiers,
        Boolean hasCode,
        int minCitations,
        PaperSortBy sortBy
) {
    public static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "cs.AI", "cs.LG", "cs.CL", "cs.CV", "cs.IR",
            "cs.SE", "cs.DB", "cs.DC", "cs.RO", "stat.ML"
    );
    public static final List<VenueTier> DEFAULT_PEER_REVIEWED_TIERS = List.of(
            VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE
    );
    public static final int MAX_KEYWORDS = 4;
    public static final int MAX_CATEGORIES = 4;
    public static final int YEAR_MIN = 1990;
    public static final int YEAR_MAX = 2100;

    private static final Pattern NON_ALNUM_SPACE = Pattern.compile("[^A-Za-z0-9 ]+");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");
    private static final int MAX_KEYWORD_LENGTH = 40;
    private static final int MAX_RATIONALE_LENGTH = 200;

    public FilterPresetAst {
        if (presetType == null) {
            throw new IllegalArgumentException("presetType must not be null");
        }
        rationale = sanitizeRationale(rationale, presetType);
        keywords = sanitizeKeywords(keywords);
        categories = sanitizeCategories(categories);
        yearFrom = clampYear(yearFrom);
        yearTo = clampYear(yearTo);
        if (yearFrom != null && yearTo != null && yearFrom > yearTo) {
            int tmp = yearFrom;
            yearFrom = yearTo;
            yearTo = tmp;
        }
        venueTiers = sanitizeVenueTiers(venueTiers);
        hasCode = Boolean.TRUE.equals(hasCode) ? Boolean.TRUE : null;
        minCitations = Math.max(0, minCitations);
        sortBy = sortBy == null ? PaperSortBy.CITATION_ACCELERATION : sortBy;
    }

    public FilterPresetAst withHasCode(Boolean newHasCode) {
        return new FilterPresetAst(
                presetType, rationale, keywords, categories, yearFrom, yearTo,
                venueTiers, newHasCode, minCitations, sortBy
        );
    }

    public FilterPresetAst withCitationsAndTiers(int newMinCitations, List<VenueTier> newVenueTiers) {
        return new FilterPresetAst(
                presetType, rationale, keywords, categories, yearFrom, yearTo,
                newVenueTiers, hasCode, newMinCitations, sortBy
        );
    }

    public FilterPresetAst withBroadenedScope() {
        return new FilterPresetAst(
                presetType, rationale, keywords, List.of(), null, null,
                venueTiers, hasCode, minCitations, sortBy
        );
    }

    public FilterPresetAst withKeywords(List<String> newKeywords) {
        return new FilterPresetAst(
                presetType, rationale, newKeywords, categories, yearFrom, yearTo,
                venueTiers, hasCode, minCitations, sortBy
        );
    }

    private static String sanitizeRationale(String raw, PresetType type) {
        if (raw == null || raw.isBlank()) {
            return switch (type) {
                case FOUNDATIONAL_LINEAGE -> "핵심 이론의 기틀이 된 고인용 선행 연구 프리셋입니다.";
                case RECENT_MOMENTUM -> "최근 빠르게 주목받는 최신 연구 동향 프리셋입니다.";
                case PRACTICAL_IMPLEMENTATION -> "재현 가능한 코드 공개 중심의 실전 구현 프리셋입니다.";
            };
        }
        String trimmed = raw.trim();
        return trimmed.length() > MAX_RATIONALE_LENGTH ? trimmed.substring(0, MAX_RATIONALE_LENGTH) : trimmed;
    }

    private static List<String> sanitizeKeywords(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String item : raw) {
            if (item == null) {
                continue;
            }
            String cleaned = MULTI_SPACE.matcher(NON_ALNUM_SPACE.matcher(item).replaceAll(" ")).replaceAll(" ").trim();
            cleaned = cleaned.toLowerCase(Locale.ROOT);
            if (cleaned.isEmpty()) {
                continue;
            }
            if (cleaned.length() > MAX_KEYWORD_LENGTH) {
                cleaned = cleaned.substring(0, MAX_KEYWORD_LENGTH).trim();
            }
            if (!cleaned.isEmpty()) {
                result.add(cleaned);
            }
            if (result.size() >= MAX_KEYWORDS) {
                break;
            }
        }
        return List.copyOf(result);
    }

    private static List<String> sanitizeCategories(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String item : raw) {
            if (item == null) {
                continue;
            }
            String trimmed = item.trim();
            if (ALLOWED_CATEGORIES.contains(trimmed)) {
                result.add(trimmed);
            }
            if (result.size() >= MAX_CATEGORIES) {
                break;
            }
        }
        return List.copyOf(result);
    }

    private static List<VenueTier> sanitizeVenueTiers(List<VenueTier> raw) {
        if (raw == null || raw.isEmpty()) {
            return DEFAULT_PEER_REVIEWED_TIERS;
        }
        LinkedHashSet<VenueTier> unique = new LinkedHashSet<>();
        for (VenueTier tier : raw) {
            if (tier != null) {
                unique.add(tier);
            }
        }
        return unique.isEmpty() ? DEFAULT_PEER_REVIEWED_TIERS : List.copyOf(new ArrayList<>(unique));
    }

    private static Integer clampYear(Integer year) {
        if (year == null) {
            return null;
        }
        if (year < YEAR_MIN) {
            return YEAR_MIN;
        }
        if (year > YEAR_MAX) {
            return YEAR_MAX;
        }
        return year;
    }
}
