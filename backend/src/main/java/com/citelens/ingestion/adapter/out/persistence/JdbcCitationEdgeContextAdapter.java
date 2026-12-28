/*
 * @citelens-id: CL-ING-AOU-014
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: paper_external_ids 기반 peer 논문 매칭 및 citation_edges 문맥·입장 배치 갱신 어댑터
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-014.md
 * @citelens-depends-on: CL-ING-POU-007, CL-SHR-DOM-001, CL-TRE-DOM-008
 * @citelens-db-tables: citation_edges, paper_external_ids
 */
package com.citelens.ingestion.adapter.out.persistence;

import com.citelens.dependencytree.domain.CitationContextSnippet;
import com.citelens.ingestion.application.port.out.CitationEdgeContextUpdatePort;
import com.citelens.shared.domain.PaperId;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcCitationEdgeContextAdapter implements CitationEdgeContextUpdatePort {
    private static final String LOOKUP_SQL = """
            SELECT
                MAX(CASE WHEN id_type = 'S2' THEN external_id END) AS s2_id,
                MAX(CASE WHEN id_type = 'DOI' THEN external_id END) AS doi,
                MAX(CASE WHEN id_type = 'ARXIV' THEN external_id END) AS arxiv_id
            FROM paper_external_ids
            WHERE paper_id = :paperId
            """;

    private static final String RESOLVE_PEER_SQL = """
            SELECT paper_id
            FROM paper_external_ids
            WHERE (id_type = 'S2' AND external_id = :s2Id)
               OR (id_type = 'DOI' AND lower(external_id) = lower(:doi))
               OR (id_type = 'ARXIV' AND external_id = :arxivId)
            LIMIT 1
            """;

    private static final String UPDATE_EDGE_SQL = """
            UPDATE citation_edges
            SET citation_contexts = CAST(:contextsJson AS jsonb),
                citation_stance = :stance,
                intent_type = CASE WHEN :intentType <> 'UNKNOWN' THEN :intentType ELSE intent_type END,
                is_influential = (is_influential OR :isInfluential),
                s2_enriched_at = :enrichedAt
            WHERE citing_paper_id = :citingId AND cited_paper_id = :citedId
            """;

    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    public JdbcCitationEdgeContextAdapter(JdbcClient jdbcClient, ObjectMapper objectMapper) {
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<PaperLookupRef> findLookupRef(PaperId paperId) {
        return jdbcClient.sql(LOOKUP_SQL)
                .param("paperId", paperId.value())
                .query((rs, rn) -> new PaperLookupRef(
                        paperId,
                        rs.getString("s2_id"),
                        rs.getString("doi"),
                        rs.getString("arxiv_id")
                ))
                .optional()
                .filter(ref -> ref.resolveS2LookupId() != null);
    }

    @Override
    @Transactional
    public int updateEdgeContexts(PaperId paperId, List<EdgeContextUpdate> updates, Instant enrichedAt) {
        if (updates == null || updates.isEmpty()) {
            return 0;
        }
        Timestamp ts = Timestamp.from(enrichedAt);
        Map<String, Optional<Long>> peerCache = new HashMap<>();
        int updatedRows = 0;
        for (EdgeContextUpdate u : updates) {
            Optional<Long> peerId = resolvePeer(u, peerCache);
            if (peerId.isEmpty() || peerId.get() == paperId.value()) {
                continue;
            }
            long citingId = u.citingIsTarget() ? paperId.value() : peerId.get();
            long citedId = u.citingIsTarget() ? peerId.get() : paperId.value();
            List<String> bounded = CitationContextSnippet.truncateSnippets(u.boundedContexts());
            int rows = jdbcClient.sql(UPDATE_EDGE_SQL)
                    .param("contextsJson", writeContextsJson(bounded))
                    .param("stance", u.stance().name())
                    .param("intentType", normalizeIntent(u.intentType()))
                    .param("isInfluential", u.isInfluential())
                    .param("enrichedAt", ts)
                    .param("citingId", citingId)
                    .param("citedId", citedId)
                    .update();
            updatedRows += rows;
        }
        return updatedRows;
    }

    private Optional<Long> resolvePeer(EdgeContextUpdate u, Map<String, Optional<Long>> cache) {
        String cacheKey = safe(u.peerS2Id()) + "|" + safe(u.peerDoi()) + "|" + safe(u.peerArxivId());
        return cache.computeIfAbsent(cacheKey, k -> jdbcClient.sql(RESOLVE_PEER_SQL)
                .param("s2Id", safeParam(u.peerS2Id()))
                .param("doi", safeParam(u.peerDoi()))
                .param("arxivId", safeParam(u.peerArxivId()))
                .query(Long.class)
                .optional());
    }

    private String normalizeIntent(String intentType) {
        return switch (intentType == null ? "" : intentType) {
            case "METHODOLOGY", "RESULT", "BACKGROUND" -> intentType;
            default -> "UNKNOWN";
        };
    }

    private String writeContextsJson(List<String> bounded) {
        try {
            return objectMapper.writeValueAsString(bounded);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private String safe(String val) {
        return val == null ? "" : val.trim().toLowerCase();
    }

    private String safeParam(String val) {
        return (val == null || val.isBlank()) ? "__NONE__" : val.trim();
    }
}
