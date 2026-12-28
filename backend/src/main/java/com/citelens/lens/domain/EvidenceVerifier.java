/*
 * @citelens-id: CL-LNS-DOM-008
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: NFKC·합자·하이픈·인용괄호 정규화 기반 문장 ID 원문 근거 검증기(>=0.90 치환)
 * @citelens-reqs: FR-402, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-008.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-002, CL-LNS-DOM-004, CL-LNS-DOM-006
 */
package com.citelens.lens.domain;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public class EvidenceVerifier {
    public static final double DEFAULT_THRESHOLD = 0.90;

    private static final Pattern LINEBREAK_HYPHEN = Pattern.compile("([A-Za-z])-\\s*\\r?\\n\\s*([A-Za-z])");
    private static final Pattern CITATION_BRACKET = Pattern.compile("\\[[0-9,\\s\\-–]+\\]");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");
    private static final int MAX_EVIDENCE_ITEMS = 2;

    private final double threshold;

    public EvidenceVerifier() {
        this(DEFAULT_THRESHOLD);
    }

    public EvidenceVerifier(double threshold) {
        if (Double.isNaN(threshold) || threshold < 0.0 || threshold > 1.0) {
            throw new IllegalArgumentException("threshold must be in [0.0, 1.0]");
        }
        this.threshold = threshold;
    }

    public String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String text = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        text = text.replace("\uFB00", "ff")
                .replace("\uFB01", "fi")
                .replace("\uFB02", "fl")
                .replace("\uFB03", "ffi")
                .replace("\uFB04", "ffl")
                .replace("\u00AD", "");
        text = LINEBREAK_HYPHEN.matcher(text).replaceAll("$1$2");
        text = CITATION_BRACKET.matcher(text).replaceAll(" ");
        text = text.toLowerCase(Locale.ROOT);
        text = NON_ALNUM.matcher(text).replaceAll(" ");
        return MULTI_SPACE.matcher(text).replaceAll(" ").trim();
    }

    public double computeMatchScore(String normalizedQuote, String normalizedSentence) {
        if (normalizedQuote.isEmpty() || normalizedSentence.isEmpty()) {
            return 0.0;
        }
        if (normalizedQuote.length() >= 8 && normalizedSentence.contains(normalizedQuote)) {
            return 1.0;
        }
        int qLen = normalizedQuote.length();
        int sLen = normalizedSentence.length();
        if (qLen >= sLen) {
            return similarity(normalizedQuote, normalizedSentence);
        }
        double best = similarity(normalizedQuote, normalizedSentence);
        int maxStart = sLen - qLen;
        int step = Math.max(1, maxStart / 40);
        for (int start = 0; start <= maxStart; start += step) {
            String window = normalizedSentence.substring(start, start + qLen);
            double score = similarity(normalizedQuote, window);
            if (score > best) {
                best = score;
            }
            if (best >= 0.999) {
                return 1.0;
            }
        }
        return Math.max(0.0, Math.min(1.0, best));
    }

    public AxisVerificationResult verifyAxis(LensAxisType axis, PaperLens.AxisContent rawAxis, IndexedDocument doc) {
        return verifyAxis(axis, rawAxis, doc, null);
    }

    public AxisVerificationResult verifyAxis(
            LensAxisType axis,
            PaperLens.AxisContent rawAxis,
            IndexedDocument doc,
            String oaSourceUrl
    ) {
        if (rawAxis == null || rawAxis.evidence().isEmpty()) {
            return omitted(axis, "No evidence citations supplied for axis " + axis.name());
        }
        List<PaperLens.Evidence> verified = new ArrayList<>();
        double bestScore = 0.0;
        int limit = Math.min(MAX_EVIDENCE_ITEMS, rawAxis.evidence().size());
        for (int i = 0; i < limit; i++) {
            PaperLens.Evidence ev = rawAxis.evidence().get(i);
            Optional<IndexedDocument.Sentence> target = doc.find(ev.sentenceId());
            if (target.isEmpty()) {
                continue;
            }
            IndexedDocument.Sentence sentence = target.get();
            String normQuote = normalize(ev.verbatimQuote());
            String normSentence = normalize(sentence.text());
            double score = computeMatchScore(normQuote, normSentence);
            if (score >= threshold) {
                IndexedDocument.SentenceNeighbors neighbors = doc.findNeighbors(sentence.sentenceId());
                // Always persist the server's exact original sentence and bounded NFR-07 neighbors (ADR-005, M-03).
                verified.add(new PaperLens.Evidence(
                        sentence.sectionTitle(),
                        sentence.sentenceId(),
                        sentence.text(),
                        Math.round(score * 1000.0) / 1000.0,
                        neighbors.before(),
                        neighbors.after(),
                        oaSourceUrl
                ));
                if (score > bestScore) {
                    bestScore = score;
                }
            }
        }
        if (verified.isEmpty()) {
            return omitted(axis, "Evidence quotes did not reach threshold " + threshold);
        }
        PaperLens.AxisContent cleaned = new PaperLens.AxisContent(
                "VERIFIED", rawAxis.headline(), rawAxis.detail(), rawAxis.priorApproach(),
                rawAxis.differentiation(), rawAxis.gain(), rawAxis.costOrConstraint(),
                rawAxis.boundary(), rawAxis.unsolvedPoint(), verified
        );
        return new AxisVerificationResult(axis, new VerificationStatus.Verified(bestScore), cleaned);
    }

    private AxisVerificationResult omitted(LensAxisType axis, String reason) {
        PaperLens.AxisContent empty = new PaperLens.AxisContent(
                "OMITTED_UNVERIFIED", null, null, null, null, null, null, null, null, List.of()
        );
        return new AxisVerificationResult(axis, new VerificationStatus.OmittedUnverified(reason), empty);
    }

    private double similarity(String a, String b) {
        int maxLen = Math.max(a.length(), b.length());
        if (maxLen == 0) {
            return 1.0;
        }
        int dist = levenshtein(a, b);
        return 1.0 - ((double) dist / maxLen);
    }

    private int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= b.length(); j++) {
                int cost = ca == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }

    public record AxisVerificationResult(
            LensAxisType axis,
            VerificationStatus status,
            PaperLens.AxisContent content
    ) {}
}
