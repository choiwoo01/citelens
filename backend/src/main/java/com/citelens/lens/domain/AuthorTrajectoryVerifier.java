/*
 * @citelens-id: CL-LNS-DOM-012
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: VerificationPolicy
 * @citelens-role: 저자 관점 진화 궤적의 논문 쌍·연대순·축·문장 ID((paperId, sentenceId)) 및 UTF-8 바이트 상한 검증기
 * @citelens-reqs: FR-404, NFR-04, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-012.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004, CL-LNS-DOM-011
 */
package com.citelens.lens.domain;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class AuthorTrajectoryVerifier {
    private static final int MAX_EVOLUTION_CHARS = 500;
    private static final int MAX_SHIFT_SUMMARY_CHARS = 350;
    private static final int MAX_TITLE_CHARS = 240;
    private static final int MAX_SHIFTS = 6;
    private static final int MAX_REFS_PER_SHIFT = 4;
    private static final int MAX_UTF8_BUDGET_BYTES = 72_000;
    private static final Set<String> VALID_AXES = buildValidAxes();

    private AuthorTrajectoryVerifier() {}

    public static AuthorTrajectory.TrajectoryView verify(
            AuthorTrajectory.TrajectoryView raw,
            Map<Long, PaperLens> storedLensesByPaper
    ) {
        Map<Long, Integer> yearsByPaper = new HashMap<>();
        List<AuthorTrajectory.RepresentativePaper> cappedPapers = new ArrayList<>();
        for (AuthorTrajectory.RepresentativePaper p : raw.papers()) {
            yearsByPaper.put(p.paperId(), p.publishedYear());
            cappedPapers.add(new AuthorTrajectory.RepresentativePaper(
                    p.paperId(), capText(p.title(), MAX_TITLE_CHARS), p.publishedYear(),
                    p.venueRaw(), p.citationCount(), p.sourceMode(), p.lensCreatedAt()
            ));
        }
        Set<Long> allowedPaperIds = new HashSet<>(storedLensesByPaper.keySet());
        Map<String, String> canonicalQuotes = buildCanonicalQuoteIndex(storedLensesByPaper);
        String evolution = capText(raw.overallEvolution(), MAX_EVOLUTION_CHARS);
        int byteBudget = MAX_UTF8_BUDGET_BYTES - utf8Bytes(evolution) - (cappedPapers.size() * 1_000);

        List<AuthorTrajectory.TrajectoryShift> verifiedShifts = new ArrayList<>();
        int omittedCount = 0;
        for (AuthorTrajectory.TrajectoryShift shift : raw.shifts()) {
            if (verifiedShifts.size() >= MAX_SHIFTS) {
                break;
            }
            if (shift == null) {
                continue;
            }
            String axis = shift.axis() == null ? "" : shift.axis().trim().toUpperCase(Locale.ROOT);
            if (!VALID_AXES.contains(axis)) {
                omittedCount++;
                continue;
            }
            if (!isValidPaperPair(shift, allowedPaperIds, yearsByPaper)) {
                omittedCount++;
                verifiedShifts.add(omittedShift(shift.fromPaperId(), shift.toPaperId(), axis,
                        "유효하지 않은 논문 쌍 또는 역순 연대 참조로 검증에서 제외되었습니다."));
                continue;
            }
            List<AuthorTrajectory.EvidenceRef> matchedRefs = filterVerifiedRefs(shift, canonicalQuotes);
            if (matchedRefs.isEmpty()) {
                omittedCount++;
                verifiedShifts.add(omittedShift(shift.fromPaperId(), shift.toPaperId(), axis,
                        "원문 문장 ID 근거 매칭 실패로 응답에서 제외되었습니다."));
                continue;
            }
            String summary = capText(shift.shiftSummary(), MAX_SHIFT_SUMMARY_CHARS);
            int estBytes = estimateShiftBytes(summary, matchedRefs);
            if (byteBudget - estBytes < 0) {
                omittedCount++;
                break;
            }
            byteBudget -= estBytes;
            verifiedShifts.add(new AuthorTrajectory.TrajectoryShift(
                    shift.fromPaperId(), shift.toPaperId(), axis, summary, "VERIFIED", matchedRefs
            ));
        }
        return new AuthorTrajectory.TrajectoryView(
                raw.author(), raw.promptVersion(), raw.schemaVersion(), raw.sourceFingerprint(),
                false, raw.modelName(), evolution, cappedPapers, verifiedShifts, omittedCount,
                Math.max(0, raw.promptTokens()), Math.max(0, raw.completionTokens()), raw.createdAt()
        );
    }

    private static boolean isValidPaperPair(
            AuthorTrajectory.TrajectoryShift shift, Set<Long> allowedIds, Map<Long, Integer> yearsByPaper
    ) {
        if (!allowedIds.contains(shift.fromPaperId()) || !allowedIds.contains(shift.toPaperId())
                || shift.fromPaperId() == shift.toPaperId()) {
            return false;
        }
        Integer fromYear = yearsByPaper.get(shift.fromPaperId());
        Integer toYear = yearsByPaper.get(shift.toPaperId());
        return fromYear == null || toYear == null || fromYear <= toYear;
    }

    private static List<AuthorTrajectory.EvidenceRef> filterVerifiedRefs(
            AuthorTrajectory.TrajectoryShift shift, Map<String, String> canonicalQuotes
    ) {
        List<AuthorTrajectory.EvidenceRef> out = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        for (AuthorTrajectory.EvidenceRef ref : shift.evidenceRefs()) {
            if (out.size() >= MAX_REFS_PER_SHIFT || ref == null || ref.sentenceId() == null) {
                continue;
            }
            // Ref MUST belong to either endpoint paper of the shift (prevents unrelated paper citation)
            if (ref.paperId() != shift.fromPaperId() && ref.paperId() != shift.toPaperId()) {
                continue;
            }
            String key = ref.paperId() + ":" + ref.sentenceId().trim();
            if (!seenKeys.add(key)) {
                continue;
            }
            String canonicalQuote = canonicalQuotes.get(key);
            if (canonicalQuote != null) {
                out.add(new AuthorTrajectory.EvidenceRef(
                        ref.paperId(), ref.sentenceId().trim(), canonicalQuote, true
                ));
            }
        }
        return out;
    }

    private static AuthorTrajectory.TrajectoryShift omittedShift(long fromId, long toId, String axis, String reason) {
        return new AuthorTrajectory.TrajectoryShift(fromId, toId, axis, reason, "OMITTED_UNVERIFIED", List.of());
    }

    private static int estimateShiftBytes(String summary, List<AuthorTrajectory.EvidenceRef> refs) {
        int total = utf8Bytes(summary) + 256;
        for (AuthorTrajectory.EvidenceRef r : refs) {
            total += utf8Bytes(r.verbatimQuote()) + 160;
        }
        return total;
    }

    private static Map<String, String> buildCanonicalQuoteIndex(Map<Long, PaperLens> lensesByPaper) {
        Map<String, String> index = new HashMap<>();
        for (Map.Entry<Long, PaperLens> entry : lensesByPaper.entrySet()) {
            long paperId = entry.getKey();
            for (PaperLens.AxisContent axis : entry.getValue().axes().values()) {
                if (axis == null || "OMITTED_UNVERIFIED".equals(axis.status())) {
                    continue;
                }
                for (PaperLens.Evidence ev : axis.evidence()) {
                    if (ev != null && ev.sentenceId() != null && !ev.verbatimQuote().isBlank()) {
                        index.putIfAbsent(paperId + ":" + ev.sentenceId().trim(), ev.verbatimQuote());
                    }
                }
            }
        }
        return index;
    }

    private static Set<String> buildValidAxes() {
        Set<String> set = new HashSet<>();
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
}
