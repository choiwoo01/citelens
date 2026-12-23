/*
 * @citelens-id: CL-FLT-DOM-006
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 순서 불변 정규화 질문·필터 AST SHA-256 캐시 해시 생성기
 * @citelens-reqs: FR-202, NFR-01
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-006.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-PPR-DOM-012
 */
package com.citelens.filterassist.domain;

import com.citelens.paper.domain.DomainProfile;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class NormalizedFilterHash {
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    private NormalizedFilterHash() {}

    public static String hashQuestion(
            String question,
            DomainProfile profile,
            boolean peerReviewedOnly,
            String promptVersion
    ) {
        String normalized = MULTI_SPACE.matcher(question == null ? "" : question.trim().toLowerCase(Locale.ROOT))
                .replaceAll(" ");
        DomainProfile effectiveProfile = profile == null ? DomainProfile.CS_AI : profile;
        String canonical = String.join("|",
                "q=" + normalized,
                "profile=" + effectiveProfile.name(),
                "peer=" + peerReviewedOnly,
                "prompt=" + (promptVersion == null ? "" : promptVersion.trim())
        );
        return sha256Hex(canonical);
    }

    public static String hashDryRun(
            FilterPresetAst ast,
            DomainProfile profile,
            boolean peerReviewedOnly
    ) {
        DomainProfile effectiveProfile = profile == null ? DomainProfile.CS_AI : profile;
        String keywords = ast.keywords().stream().sorted().collect(Collectors.joining(","));
        String categories = ast.categories().stream().sorted().collect(Collectors.joining(","));
        String tiers = ast.venueTiers().stream().map(Enum::name).sorted().collect(Collectors.joining(","));
        String canonical = String.join("|",
                "kw=" + keywords,
                "cat=" + categories,
                "tier=" + tiers,
                "yf=" + String.valueOf(ast.yearFrom()),
                "yt=" + String.valueOf(ast.yearTo()),
                "code=" + String.valueOf(ast.hasCode()),
                "mc=" + ast.minCitations(),
                "sort=" + ast.sortBy().name(),
                "profile=" + effectiveProfile.name(),
                "peer=" + peerReviewedOnly
        );
        return sha256Hex(canonical);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
