/*
 * @citelens-id: CL-LNS-DOM-006
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델
 * @citelens-reqs: FR-402, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-006.md
 * @citelens-depends-on: CL-SHR-DOM-001
 */
package com.citelens.lens.domain;

import com.citelens.shared.domain.PaperId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public record IndexedDocument(
        PaperId paperId,
        String title,
        String sourceMode,
        List<Sentence> sentences,
        Map<String, Sentence> byId
) {
    private static final int MAX_PROMPT_CHARS = 18_000;
    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.!?])\\s+");
    private static final Pattern SENTENCE_ID_PATTERN = Pattern.compile("^sec[0-9]+_s[0-9]+$");

    public IndexedDocument {
        Objects.requireNonNull(paperId, "paperId must not be null");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (!"FULL_TEXT_VERIFIED".equals(sourceMode) && !"ABSTRACT_ONLY".equals(sourceMode)) {
            throw new IllegalArgumentException("Unsupported sourceMode: " + sourceMode);
        }
        sentences = sentences == null ? List.of() : List.copyOf(sentences);
        if (byId == null || byId.isEmpty()) {
            Map<String, Sentence> map = new LinkedHashMap<>();
            for (Sentence s : sentences) {
                map.put(s.sentenceId(), s);
            }
            byId = Map.copyOf(map);
        } else {
            byId = Map.copyOf(byId);
        }
    }

    public static IndexedDocument of(PaperId paperId, String title, String sourceMode, List<Sentence> sentences) {
        return new IndexedDocument(paperId, title, sourceMode, sentences, Map.of());
    }

    public static IndexedDocument fromAbstract(PaperId paperId, String title, String abstractText) {
        List<Sentence> list = new ArrayList<>();
        if (abstractText != null && !abstractText.isBlank()) {
            String[] parts = SENTENCE_SPLIT.split(abstractText.trim());
            int idx = 1;
            for (String part : parts) {
                String cleaned = part.trim();
                if (!cleaned.isEmpty()) {
                    list.add(new Sentence(String.format("sec0_s%02d", idx++), "Abstract", cleaned));
                }
            }
            if (list.isEmpty()) {
                list.add(new Sentence("sec0_s01", "Abstract", abstractText.trim()));
            }
        }
        return IndexedDocument.of(paperId, title, "ABSTRACT_ONLY", list);
    }

    public Optional<Sentence> find(String sentenceId) {
        if (sentenceId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(sentenceId.trim()));
    }

    public SentenceNeighbors findNeighbors(String sentenceId) {
        if (sentenceId == null) {
            return SentenceNeighbors.EMPTY;
        }
        String key = sentenceId.trim();
        for (int i = 0; i < sentences.size(); i++) {
            Sentence cur = sentences.get(i);
            if (!cur.sentenceId().equals(key)) {
                continue;
            }
            String curPrefix = sectionPrefix(cur.sentenceId());
            String before = (i > 0 && sameSection(sentences.get(i - 1), cur, curPrefix))
                    ? sentences.get(i - 1).text()
                    : null;
            String after = (i + 1 < sentences.size() && sameSection(sentences.get(i + 1), cur, curPrefix))
                    ? sentences.get(i + 1).text()
                    : null;
            return new SentenceNeighbors(before, after);
        }
        return SentenceNeighbors.EMPTY;
    }

    private static boolean sameSection(Sentence other, Sentence current, String currentPrefix) {
        return other.sectionTitle().equals(current.sectionTitle())
                && sectionPrefix(other.sentenceId()).equals(currentPrefix);
    }

    private static String sectionPrefix(String sentenceId) {
        int idx = sentenceId.indexOf("_s");
        return idx > 0 ? sentenceId.substring(0, idx) : sentenceId;
    }

    public record SentenceNeighbors(String before, String after) {
        public static final SentenceNeighbors EMPTY = new SentenceNeighbors(null, null);
    }

    public String toPromptText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(title).append('\n');
        for (Sentence s : sentences) {
            String line = "[" + s.sentenceId() + "] (" + s.sectionTitle() + ") " + s.text() + '\n';
            if (sb.length() + line.length() > MAX_PROMPT_CHARS) {
                break;
            }
            sb.append(line);
        }
        return sb.toString();
    }

    public record Sentence(String sentenceId, String sectionTitle, String text) {
        public Sentence {
            if (sentenceId == null || !SENTENCE_ID_PATTERN.matcher(sentenceId).matches()) {
                throw new IllegalArgumentException("Invalid sentenceId: " + sentenceId);
            }
            sectionTitle = (sectionTitle == null || sectionTitle.isBlank()) ? "Body" : sectionTitle.trim();
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException("Sentence text must not be blank");
            }
            text = text.trim();
        }
    }
}
