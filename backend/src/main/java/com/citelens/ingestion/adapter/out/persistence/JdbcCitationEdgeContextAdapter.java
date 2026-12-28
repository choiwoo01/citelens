/*
 * @citelens-id: CL-ING-AOU-014
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: paper_external_ids 배치 매칭 및 citation_edges 문맥·입장 비파괴 갱신 어댑터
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
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcCitationEdgeContextAdapter implements CitationEdgeContextUpdatePort {
    private static final Logger log = LoggerFactory.getLogger(JdbcCitationEdgeContextAdapter.class);
    private static final int MAX_JSON_CHARS = 1_200;

    private static final String LOOKUP_SQL = """
            SELECT
                MAX(CASE WHEN id_type = 'S2' THEN external_id END) AS s2_id,
                MAX(CASE WHEN id_type = 'DOI' THEN external_id END) AS doi,
                MAX(CASE WHEN id_type = 'ARXIV' THEN external_id END) AS arxiv_id
            FROM paper_external_ids
            WHERE paper_id = :paperId
            """;

    private static final String BATCH_RESOLVE_PEERS_SQL = """
            SELECT id_type, external_id, paper_id
            FROM paper_external_ids
            WHERE (id_type = 'S2' AND external_id = ANY(?))
               OR (id_type = 'DOI' AND lower(external_id) = ANY(?))
               OR (id_type = 'ARXIV' AND external_id = ANY(?))
            ORDER BY CASE id_type WHEN 'S2' THEN 1 WHEN 'DOI' THEN 2 ELSE 3 END, paper_id ASC
            """;

    private static final String UPDATE_EDGE_SQL = """
            UPDATE citation_edges
            SET citation_contexts = CASE
                    WHEN jsonb_array_length(CAST(:contextsJson AS jsonb)) > 0
                    THEN CAST(:contextsJson AS jsonb)
                    ELSE citation_contexts
                END,
                citation_stance = CASE
                    WHEN :stance <> 'UNCLASSIFIED' THEN :stance
                    ELSE citation_stance
                END,
                intent_type = CASE WHEN :intentType <> 'UNKNOWN' THEN :intentType ELSE intent_type END,
                is_influential = (is_influential OR :isInfluential),
                s2_enriched_at = :enrichedAt
            WHERE citing_paper_id = :citingId AND cited_paper_id = :citedId
            """;

    private final JdbcClient jdbcClient;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcCitationEdgeContextAdapter(
            JdbcClient jdbcClient, JdbcTemplate jdbcTemplate, ObjectMapper objectMapper
    ) {
        this.jdbcClient = jdbcClient;
        this.jdbcTemplate = jdbcTemplate;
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
        ResolvedPeers peers = batchResolvePeers(updates);
        Timestamp ts = Timestamp.from(enrichedAt);
        int updatedRows = 0;
        for (EdgeContextUpdate u : updates) {
            Long peerId = peers.match(u);
            if (peerId == null || peerId == paperId.value()) {
                continue;
            }
            long citingId = u.citingIsTarget() ? paperId.value() : peerId;
            long citedId = u.citingIsTarget() ? peerId : paperId.value();
            List<String> bounded = CitationContextSnippet.truncateSnippets(u.boundedContexts());
            updatedRows += jdbcClient.sql(UPDATE_EDGE_SQL)
                    .param("contextsJson", writeContextsJson(bounded))
                    .param("stance", u.stance().name())
                    .param("intentType", normalizeIntent(u.intentType()))
                    .param("isInfluential", u.isInfluential())
                    .param("enrichedAt", ts)
                    .param("citingId", citingId)
                    .param("citedId", citedId)
                    .update();
        }
        return updatedRows;
    }

    private ResolvedPeers batchResolvePeers(List<EdgeContextUpdate> updates) {
        Set<String> s2Ids = new HashSet<>();
        Set<String> lowerDois = new HashSet<>();
        Set<String> arxivIds = new HashSet<>();
        for (EdgeContextUpdate u : updates) {
            if (hasText(u.peerS2Id())) s2Ids.add(u.peerS2Id().trim());
            if (hasText(u.peerDoi())) lowerDois.add(u.peerDoi().trim().toLowerCase(Locale.ROOT));
            if (hasText(u.peerArxivId())) arxivIds.add(u.peerArxivId().trim());
        }
        Map<String, Long> byS2 = new HashMap<>();
        Map<String, Long> byDoiLower = new HashMap<>();
        Map<String, Long> byArxiv = new HashMap<>();
        if (s2Ids.isEmpty() && lowerDois.isEmpty() && arxivIds.isEmpty()) {
            return new ResolvedPeers(byS2, byDoiLower, byArxiv);
        }
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(BATCH_RESOLVE_PEERS_SQL);
            ps.setArray(1, con.createArrayOf("text", s2Ids.toArray(String[]::new)));
            ps.setArray(2, con.createArrayOf("text", lowerDois.toArray(String[]::new)));
            ps.setArray(3, con.createArrayOf("text", arxivIds.toArray(String[]::new)));
            return ps;
        }, rs -> {
            String type = rs.getString("id_type");
            String extId = rs.getString("external_id");
            long pid = rs.getLong("paper_id");
            if ("S2".equals(type)) byS2.putIfAbsent(extId, pid);
            else if ("DOI".equals(type)) byDoiLower.putIfAbsent(extId.toLowerCase(Locale.ROOT), pid);
            else if ("ARXIV".equals(type)) byArxiv.putIfAbsent(extId, pid);
        });
        return new ResolvedPeers(byS2, byDoiLower, byArxiv);
    }

    private String normalizeIntent(String intentType) {
        return switch (intentType == null ? "" : intentType) {
            case "METHODOLOGY", "RESULT", "BACKGROUND" -> intentType;
            default -> "UNKNOWN";
        };
    }

    private String writeContextsJson(List<String> bounded) {
        try {
            String json = objectMapper.writeValueAsString(bounded);
            if (json.length() > MAX_JSON_CHARS) {
                log.warn("Serialized citation_contexts exceeded {} chars ({}); falling back to empty array",
                        MAX_JSON_CHARS, json.length());
                return "[]";
            }
            return json;
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize citation_contexts: {}", ex.getClass().getSimpleName());
            return "[]";
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private record ResolvedPeers(Map<String, Long> byS2, Map<String, Long> byDoiLower, Map<String, Long> byArxiv) {
        Long match(EdgeContextUpdate u) {
            if (u.peerS2Id() != null) {
                Long hit = byS2.get(u.peerS2Id().trim());
                if (hit != null) return hit;
            }
            if (u.peerDoi() != null) {
                Long hit = byDoiLower.get(u.peerDoi().trim().toLowerCase(Locale.ROOT));
                if (hit != null) return hit;
            }
            if (u.peerArxivId() != null) {
                return byArxiv.get(u.peerArxivId().trim());
            }
            return null;
        }
    }
}
