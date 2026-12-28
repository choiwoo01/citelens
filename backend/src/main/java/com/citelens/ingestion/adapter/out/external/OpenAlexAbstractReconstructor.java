/*
 * @citelens-id: CL-ING-AOU-020
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExplicitMapper
 * @citelens-role: OpenAlex abstract_inverted_index 역색인 초록 복원 헬퍼
 * @citelens-reqs: FR-102, FR-103
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-020.md
 * @citelens-depends-on: none
 */
package com.citelens.ingestion.adapter.out.external;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

@Component
public class OpenAlexAbstractReconstructor {
    private static final int MAX_ABSTRACT_WORDS = 2_000;

    public String reconstruct(JsonNode inverted) {
        if (inverted == null || !inverted.isObject() || inverted.isEmpty()) {
            return null;
        }
        int maxIdx = -1;
        var fields = inverted.fields();
        while (fields.hasNext()) {
            for (JsonNode pos : fields.next().getValue()) {
                maxIdx = Math.max(maxIdx, pos.asInt(-1));
            }
        }
        if (maxIdx < 0 || maxIdx > MAX_ABSTRACT_WORDS) {
            return null;
        }
        String[] words = new String[maxIdx + 1];
        var it = inverted.fields();
        while (it.hasNext()) {
            var e = it.next();
            for (JsonNode pos : e.getValue()) {
                int idx = pos.asInt(-1);
                if (idx >= 0 && idx < words.length) {
                    words[idx] = e.getKey();
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w != null) {
                sb.append(sb.isEmpty() ? "" : " ").append(w);
            }
        }
        return sb.toString();
    }
}
