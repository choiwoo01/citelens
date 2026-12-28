/*
 * @citelens-id: CL-LNS-DOM-012
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: VerificationPolicy
 * @citelens-role: 저자 관점 진화 궤적의 논문 ID·원문 문장 ID((paperId, sentenceId)) 결정론적 검증기
 * @citelens-reqs: FR-404, NFR-04, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-012.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-011
 */
package com.citelens.lens.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AuthorTrajectoryVerifier {
    private static final int MAX_EVOLUTION_CHARS = 700;
    private static final int MAX_SHIFT_SUMMARY_CHARS = 500;
    private static final int MAX_SHIFTS = 8;

    private AuthorTrajectoryVerifier() {}

    public static AuthorTrajectory.TrajectoryView verify(
            AuthorTrajectory.TrajectoryView raw,
            Map<Long, PaperLens> storedLensesByPaper
    ) {
        Set<Long> allowedPaperIds = new HashSet<>(storedLensesByPaper.keySet());
        Map<String, String> canonicalQuotes = buildCanonicalQuoteIndex(storedLensesByPaper);

        List<AuthorTrajectory.TrajectoryShift> verifiedShifts = new ArrayList<>();
        int omittedCount = 0;
        for (AuthorTrajectory.TrajectoryShift shift : raw.shifts()) {
            if (verifiedShifts.size() >= MAX_SHIFTS || shift == null) {
                break;
            }
            if (!allowedPaperIds.contains(shift.fromPaperId())
                    || !allowedPaperIds.contains(shift.toPaperId())
                    || shift.fromPaperId() == shift.toPaperId()) {
                omittedCount++;
                verifiedShifts.add(new AuthorTrajectory.TrajectoryShift(
                        shift.fromPaperId(), shift.toPaperId(), shift.axis(),
                        "유효하지 않은 논문 쌍 참조로 인해 검증에서 제외되었습니다.",
                        "OMITTED_UNVERIFIED", List.of()
                ));
                continue;
            }
            List<AuthorTrajectory.EvidenceRef> matchedRefs = new ArrayList<>();
            for (AuthorTrajectory.EvidenceRef ref : shift.evidenceRefs()) {
                if (ref == null || ref.sentenceId() == null) {
                    continue;
                }
                String key = ref.paperId() + ":" + ref.sentenceId().trim();
                String canonicalQuote = canonicalQuotes.get(key);
                if (canonicalQuote != null) {
                    matchedRefs.add(new AuthorTrajectory.EvidenceRef(
                            ref.paperId(), ref.sentenceId().trim(), canonicalQuote, true
                    ));
                }
            }
            if (matchedRefs.isEmpty()) {
                omittedCount++;
                verifiedShifts.add(new AuthorTrajectory.TrajectoryShift(
                        shift.fromPaperId(), shift.toPaperId(), shift.axis(),
                        "원문 문장 ID 근거 매칭 실패로 응답에서 제외되었습니다.",
                        "OMITTED_UNVERIFIED", List.of()
                ));
            } else {
                verifiedShifts.add(new AuthorTrajectory.TrajectoryShift(
                        shift.fromPaperId(), shift.toPaperId(), shift.axis(),
                        capText(shift.shiftSummary(), MAX_SHIFT_SUMMARY_CHARS),
                        "VERIFIED", matchedRefs
                ));
            }
        }
        return new AuthorTrajectory.TrajectoryView(
                raw.author(), raw.promptVersion(), raw.schemaVersion(), raw.sourceFingerprint(),
                false, raw.modelName(), capText(raw.overallEvolution(), MAX_EVOLUTION_CHARS),
                raw.papers(), verifiedShifts, omittedCount,
                raw.promptTokens(), raw.completionTokens(), raw.createdAt()
        );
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
