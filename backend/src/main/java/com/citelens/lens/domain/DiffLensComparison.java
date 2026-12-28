/*
 * @citelens-id: CL-LNS-DOM-010
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: 다중 논문 5축 비교 매트릭스(Diff Lens) 불변 모델, 버전 포함 SHA-256 해시 및 ID/바이트 정제기
 * @citelens-reqs: FR-403, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-010.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004, CL-PPR-DOM-014, CL-SHR-DOM-001
 */
package com.citelens.lens.domain;

import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DiffLensComparison {
    public static final int MIN_PAPERS = 2;
    public static final int MAX_PAPERS = 5;
    private static final int MAX_SUMMARY_CHARS = 400;
    private static final int MAX_ITEM_CHARS = 300;
    private static final int MAX_ITEMS_PER_BUCKET = 5;
    private static final int MAX_UTF8_BUDGET_BYTES = 48_000;
    private static final Set<String> VALID_AXES = buildValidAxes();

    private DiffLensComparison() {}

    public static String computeComparisonHash(
            List<Long> allPaperIds, String promptVersion, Map<Long, PaperLens> lensesByPaper
    ) {
        return computeComparisonHash(allPaperIds, promptVersion, 1, lensesByPaper);
    }

    public static String computeComparisonHash(
            List<Long> allPaperIds, String promptVersion, int synthesisSchemaVersion, Map<Long, PaperLens> lensesByPaper
    ) {
        List<Long> sortedIds = new ArrayList<>(allPaperIds);
        sortedIds.sort(Comparator.naturalOrder());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sortedIds.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(sortedIds.get(i));
        }
        sb.append(':').append(promptVersion == null ? "" : promptVersion.trim())
                .append(":sv").append(synthesisSchemaVersion).append(':');
        List<Long> lensIds = new ArrayList<>(lensesByPaper.keySet());
        lensIds.sort(Comparator.naturalOrder());
        for (int i = 0; i < lensIds.size(); i++) {
            Long id = lensIds.get(i);
            PaperLens lens = lensesByPaper.get(id);
            if (i > 0) {
                sb.append('|');
            }
            sb.append(id).append(':').append(lens.sourceMode())
                    .append(":s").append(lens.schemaVersion())
                    .append(':').append(lens.promptVersion().value())
                    .append(':').append(lens.createdAt().toEpochMilli());
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public static DiffSynthesis sanitizeSynthesis(DiffSynthesis raw, Set<Long> validAnalyzedPaperIds) {
        String exec = capText(raw.executiveSummary(), MAX_SUMMARY_CHARS);
        int[] byteBudget = {MAX_UTF8_BUDGET_BYTES - utf8Bytes(exec) - 1024};
        List<SynthesisItem> consensus = sanitizeItems(raw.consensus(), validAnalyzedPaperIds, byteBudget);
        List<SynthesisItem> conflicts = sanitizeItems(raw.conflicts(), validAnalyzedPaperIds, byteBudget);
        List<SynthesisItem> gaps = sanitizeItems(raw.researchGaps(), validAnalyzedPaperIds, byteBudget);
        return new DiffSynthesis(
                raw.comparisonHash(), raw.promptVersion(), raw.schemaVersion(), raw.modelName(),
                exec, consensus, conflicts, gaps, raw.cacheHit(),
                Math.max(0, raw.promptTokens()), Math.max(0, raw.completionTokens()), raw.createdAt()
        );
    }

    private static List<SynthesisItem> sanitizeItems(
            List<SynthesisItem> items, Set<Long> validIds, int[] byteBudget
    ) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<SynthesisItem> out = new ArrayList<>();
        for (SynthesisItem item : items) {
            if (out.size() >= MAX_ITEMS_PER_BUCKET) {
                break;
            }
            if (item == null || item.axis() == null) {
                continue;
            }
            String axis = item.axis().trim().toUpperCase(java.util.Locale.ROOT);
            if (!VALID_AXES.contains(axis)) {
                continue;
            }
            List<Long> kept = item.citedPaperIds().stream()
                    .filter(id -> id != null && validIds.contains(id))
                    .distinct().sorted().toList();
            String summary = capText(item.summary(), MAX_ITEM_CHARS);
            int estBytes = utf8Bytes(summary) + 160;
            if (kept.isEmpty() || summary.isEmpty() || byteBudget[0] - estBytes < 0) {
                continue;
            }
            byteBudget[0] -= estBytes;
            out.add(new SynthesisItem(axis, summary, kept));
        }
        return out;
    }

    private static Set<String> buildValidAxes() {
        Set<String> set = new java.util.HashSet<>();
        for (LensAxisType t : EnumSet.allOf(LensAxisType.class)) {
            set.add(t.name());
        }
        return Set.copyOf(set);
    }

    private static int utf8Bytes(String text) {
        return text == null ? 0 : text.getBytes(StandardCharsets.UTF_8).length;
    }

    private static String capText(String raw, int maxChars) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() <= maxChars) {
            return trimmed;
        }
        int end = maxChars;
        if (Character.isHighSurrogate(trimmed.charAt(end - 1))) {
            end--;
        }
        return trimmed.substring(0, Math.max(0, end)).trim();
    }

    public record PaperDescriptor(
            PaperId paperId, String title, Integer publishedYear, String venueRaw,
            ReviewStatus reviewStatus, boolean lensAvailable, String sourceMode, Instant lensCreatedAt
    ) {}

    public record MatrixCell(
            long paperId, boolean available, String sourceMode, String status,
            String headline, String detail, List<PaperLens.Evidence> evidence
    ) {
        public MatrixCell {
            evidence = evidence == null ? List.of() : List.copyOf(evidence);
        }
    }

    public record MatrixRow(LensAxisType axis, List<MatrixCell> cells) {
        public MatrixRow {
            cells = cells == null ? List.of() : List.copyOf(cells);
        }
    }

    public record SynthesisItem(String axis, String summary, List<Long> citedPaperIds) {
        public SynthesisItem {
            citedPaperIds = citedPaperIds == null ? List.of() : List.copyOf(citedPaperIds);
        }
    }

    public record DiffSynthesis(
            String comparisonHash, String promptVersion, int schemaVersion, String modelName,
            String executiveSummary, List<SynthesisItem> consensus, List<SynthesisItem> conflicts,
            List<SynthesisItem> researchGaps, boolean cacheHit, int promptTokens,
            int completionTokens, Instant createdAt
    ) {
        public DiffSynthesis {
            consensus = consensus == null ? List.of() : List.copyOf(consensus);
            conflicts = conflicts == null ? List.of() : List.copyOf(conflicts);
            researchGaps = researchGaps == null ? List.of() : List.copyOf(researchGaps);
        }
    }

    public record EnqueuedJobRef(long paperId, UUID jobId, String status, boolean alreadyCompleted) {}

    public record DiffLensResult(
            String comparisonHash, List<PaperDescriptor> papers, List<MatrixRow> matrix,
            List<Long> missingLensPaperIds, List<Long> skippedEnqueuePaperIds,
            List<EnqueuedJobRef> enqueuedJobs, DiffSynthesis synthesis
    ) {
        public DiffLensResult {
            papers = papers == null ? List.of() : List.copyOf(papers);
            matrix = matrix == null ? List.of() : List.copyOf(matrix);
            missingLensPaperIds = missingLensPaperIds == null ? List.of() : List.copyOf(missingLensPaperIds);
            skippedEnqueuePaperIds = skippedEnqueuePaperIds == null ? List.of() : List.copyOf(skippedEnqueuePaperIds);
            enqueuedJobs = enqueuedJobs == null ? List.of() : List.copyOf(enqueuedJobs);
        }
    }
}
