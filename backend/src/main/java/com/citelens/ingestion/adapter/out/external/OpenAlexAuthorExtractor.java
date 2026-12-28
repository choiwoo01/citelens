/*
 * @citelens-id: CL-ING-AOU-015
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExplicitMapper
 * @citelens-role: OpenAlex authorships JSON에서 정규화 저자 목록(최대 20명) 추출기
 * @citelens-reqs: FR-103, FR-404
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-015.md
 * @citelens-depends-on: CL-PPR-DOM-021
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.paper.domain.PaperAuthorDraft;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class OpenAlexAuthorExtractor {
    private static final int MAX_AUTHORS = 20;
    private static final Pattern AUTHOR_ID_PATTERN = Pattern.compile("^A[0-9]{1,32}$");

    public List<PaperAuthorDraft> extract(JsonNode authorshipsNode) {
        if (authorshipsNode == null || !authorshipsNode.isArray() || authorshipsNode.isEmpty()) {
            return List.of();
        }
        List<PaperAuthorDraft> out = new ArrayList<>();
        Set<String> seenIds = new LinkedHashSet<>();
        int pos = 1;
        for (JsonNode entry : authorshipsNode) {
            if (out.size() >= MAX_AUTHORS) {
                break;
            }
            JsonNode author = entry.path("author");
            String authorId = normalizeAuthorId(author.path("id").asText(""));
            String displayName = author.path("display_name").asText("").trim();
            if (authorId == null || displayName.isEmpty() || !seenIds.add(authorId)) {
                continue;
            }
            String orcid = normalizeOrcid(author.path("orcid").asText(null));
            boolean corresponding = entry.path("is_corresponding").asBoolean(false);
            out.add(new PaperAuthorDraft(authorId, displayName, orcid, pos++, corresponding));
        }
        return out;
    }

    private String normalizeAuthorId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        int slash = trimmed.lastIndexOf('/');
        String candidate = slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
        return AUTHOR_ID_PATTERN.matcher(candidate).matches() ? candidate : null;
    }

    private String normalizeOrcid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        int slash = trimmed.lastIndexOf('/');
        return slash >= 0 && slash < trimmed.length() - 1 ? trimmed.substring(slash + 1) : trimmed;
    }
}
