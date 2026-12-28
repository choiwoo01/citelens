/*
 * @citelens-id: CL-LNS-DOM-011
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 불변 도메인 모델 및 지문 계산기
 * @citelens-reqs: FR-404, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-011.md
 * @citelens-depends-on: CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.domain;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

public final class AuthorTrajectory {
    public static final int MIN_PAPERS = 2;
    public static final int MAX_PAPERS = 6;
    private static final Pattern AUTHOR_ID_PATTERN = Pattern.compile("^A[0-9]{1,32}$");

    private AuthorTrajectory() {}

    public static String normalizeAuthorId(String raw) {
        if (raw == null) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "authorId must not be blank");
        }
        if (!AUTHOR_ID_PATTERN.matcher(raw).matches()) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "Invalid OpenAlex authorId format (expected A<digits>)"
            );
        }
        return raw;
    }

    public static String computeSourceFingerprint(
            String promptVersion, int trajectorySchemaVersion,
            List<RepresentativePaper> papers, java.util.Map<Long, PaperLens> lensesByPaper
    ) {
        StringBuilder sb = new StringBuilder(promptVersion == null ? "" : promptVersion.trim())
                .append(":sv").append(trajectorySchemaVersion).append(':');
        for (int i = 0; i < papers.size(); i++) {
            RepresentativePaper p = papers.get(i);
            PaperLens lens = lensesByPaper != null ? lensesByPaper.get(p.paperId()) : null;
            if (i > 0) {
                sb.append('|');
            }
            sb.append(p.paperId()).append(':').append(p.sourceMode());
            if (lens != null) {
                sb.append(":ls").append(lens.schemaVersion()).append(':').append(lens.promptVersion().value());
            }
            sb.append(':').append(p.lensCreatedAt().toEpochMilli());
        }
        return sha256Hex(sb.toString());
    }

    public static String computeSourceFingerprint(String promptVersion, List<RepresentativePaper> papers) {
        return computeSourceFingerprint(promptVersion, 1, papers, java.util.Map.of());
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record AuthorProfile(
            String openAlexAuthorId,
            String displayName,
            String orcid,
            int peerReviewedPaperCount,
            int analyzedPaperCount
    ) {}

    public record PaperAuthorItem(
            String openAlexAuthorId,
            String displayName,
            String orcid,
            int authorPosition,
            boolean corresponding,
            int peerReviewedPaperCount,
            int analyzedPaperCount
    ) {}

    public record RepresentativePaper(
            long paperId,
            String title,
            Integer publishedYear,
            String venueRaw,
            int citationCount,
            String sourceMode,
            Instant lensCreatedAt
    ) {}

    public record EvidenceRef(
            long paperId,
            String sentenceId,
            String verbatimQuote,
            boolean verified
    ) {}

    public record TrajectoryShift(
            long fromPaperId,
            long toPaperId,
            String axis,
            String shiftSummary,
            String verificationStatus,
            List<EvidenceRef> evidenceRefs
    ) {
        public TrajectoryShift {
            evidenceRefs = evidenceRefs == null ? List.of() : List.copyOf(evidenceRefs);
        }
    }

    public record TrajectoryView(
            AuthorProfile author,
            String promptVersion,
            int schemaVersion,
            String sourceFingerprint,
            boolean stale,
            String modelName,
            String overallEvolution,
            List<RepresentativePaper> papers,
            List<TrajectoryShift> shifts,
            int omittedShiftCount,
            int promptTokens,
            int completionTokens,
            Instant createdAt
    ) {
        public TrajectoryView {
            papers = papers == null ? List.of() : List.copyOf(papers);
            shifts = shifts == null ? List.of() : List.copyOf(shifts);
        }
    }
}
