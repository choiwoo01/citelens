/*
 * @citelens-id: CL-TRE-AOU-005
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRecursiveCteAdapter
 * @citelens-role: statement_timeout(1s)·truncated 가드 기반 FORWARD 1~3홉 철회 영향 반경(<=100편) 집계 어댑터
 * @citelens-reqs: FR-304, NFR-02, NFR-05
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AOU-005.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-014, CL-SHR-DOM-001, CL-TRE-DOM-007, CL-TRE-DOM-012, CL-TRE-POU-005
 * @citelens-db-tables: papers, citation_edges
 */
package com.citelens.dependencytree.adapter.out.persistence;

import com.citelens.dependencytree.application.port.out.RetractionImpactQueryPort;
import com.citelens.dependencytree.domain.CitationStance;
import com.citelens.dependencytree.domain.RetractionImpactReport;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.PaperId;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Repository
public class JdbcRetractionImpactAdapter implements RetractionImpactQueryPort {
    private static final Logger log = LoggerFactory.getLogger(JdbcRetractionImpactAdapter.class);
    private static final int MAX_IMPACTED_PAPERS = 100;
    private static final int STATEMENT_TIMEOUT_MS = 1_000;

    private static final String SEED_SQL = """
            SELECT id, title, review_status, retraction_reason, retraction_notice_doi
            FROM papers
            WHERE id = :seedId AND merged_into_id IS NULL
            """;

    private static final String IMPACT_CTE_SQL = """
            WITH RECURSIVE blast(citing_paper_id, cited_paper_id, depth, intent_type, citation_stance, is_influential) AS (
                SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.intent_type, e.citation_stance, e.is_influential
                FROM LATERAL (
                    SELECT citing_paper_id, cited_paper_id, intent_type, citation_stance, is_influential
                    FROM citation_edges
                    WHERE cited_paper_id = :seedId
                    ORDER BY base_edge_score DESC, citing_paper_id ASC
                    LIMIT 30
                ) e
                UNION ALL
                SELECT ne.citing_paper_id, ne.cited_paper_id, b.depth + 1, ne.intent_type, ne.citation_stance, ne.is_influential
                FROM blast b
                CROSS JOIN LATERAL (
                    SELECT citing_paper_id, cited_paper_id, intent_type, citation_stance, is_influential
                    FROM citation_edges
                    WHERE cited_paper_id = b.citing_paper_id
                    ORDER BY base_edge_score DESC, citing_paper_id ASC
                    LIMIT 30
                ) ne
                WHERE b.depth < :maxHops
            ) CYCLE citing_paper_id SET is_cycle USING path,
            deduped AS (
                SELECT b.citing_paper_id AS paper_id,
                       b.depth AS hop,
                       b.intent_type,
                       b.citation_stance,
                       b.is_influential,
                       ROW_NUMBER() OVER (
                           PARTITION BY b.citing_paper_id
                           ORDER BY b.depth ASC,
                                    CASE WHEN b.intent_type IN ('METHODOLOGY', 'RESULT') THEN 0 ELSE 1 END ASC,
                                    b.is_influential DESC,
                                    b.cited_paper_id ASC,
                                    b.citation_stance ASC
                       ) AS rn
                FROM blast b
                WHERE NOT b.is_cycle AND b.citing_paper_id <> :seedId
            )
            SELECT p.id, p.title, p.published_year, p.venue_tier, p.review_status,
                   d.hop, d.intent_type, d.citation_stance, d.is_influential
            FROM deduped d
            JOIN papers p ON p.id = d.paper_id
            WHERE d.rn = 1 AND p.merged_into_id IS NULL
            ORDER BY d.hop ASC,
                     CASE WHEN d.intent_type IN ('METHODOLOGY', 'RESULT') THEN 0 ELSE 1 END ASC,
                     d.is_influential DESC,
                     p.citation_count DESC,
                     p.id ASC
            LIMIT :limit
            """;

    private final JdbcClient jdbcClient;
    private final TransactionTemplate readOnlyTxTemplate;

    public JdbcRetractionImpactAdapter(JdbcClient jdbcClient, PlatformTransactionManager transactionManager) {
        this.jdbcClient = jdbcClient;
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setReadOnly(true);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.readOnlyTxTemplate = template;
    }

    @Override
    public Optional<RetractionImpactReport> findImpactReport(PaperId seedPaperId, int maxHops) {
        int safeHops = Math.max(1, Math.min(3, maxHops));
        long seedId = seedPaperId.value();
        AtomicReference<SeedInfo> seedRef = new AtomicReference<>();
        try {
            return readOnlyTxTemplate.execute(status -> runTimedQuery(seedId, safeHops, seedRef));
        } catch (DataAccessException ex) {
            if (isTimeout(ex)) {
                log.warn("Retraction impact query timed out after {}ms for seed={}; returning truncated fallback",
                        STATEMENT_TIMEOUT_MS, seedId);
                SeedInfo seed = seedRef.get();
                return Optional.of(new RetractionImpactReport(
                        seedId,
                        seed != null ? seed.title() : "",
                        seed != null ? seed.status() : ReviewStatus.PEER_REVIEWED,
                        seed != null ? seed.retractionReason() : null,
                        seed != null ? seed.retractionNoticeDoi() : null,
                        safeHops, 0, 0, true, Map.of(), List.of()
                ));
            }
            throw ex;
        }
    }

    private Optional<RetractionImpactReport> runTimedQuery(long seedId, int safeHops, AtomicReference<SeedInfo> seedRef) {
        jdbcClient.sql("SET LOCAL statement_timeout = " + STATEMENT_TIMEOUT_MS).update();
        Optional<SeedInfo> seedOpt = jdbcClient.sql(SEED_SQL)
                .param("seedId", seedId)
                .query((rs, rn) -> new SeedInfo(
                        rs.getLong("id"),
                        rs.getString("title"),
                        ReviewStatus.valueOf(rs.getString("review_status")),
                        rs.getString("retraction_reason"),
                        rs.getString("retraction_notice_doi")
                ))
                .optional();
        if (seedOpt.isEmpty()) {
            return Optional.empty();
        }
        SeedInfo seed = seedOpt.get();
        seedRef.set(seed);
        List<RetractionImpactReport.ImpactedPaper> fetched = jdbcClient.sql(IMPACT_CTE_SQL)
                .param("seedId", seed.id())
                .param("maxHops", safeHops)
                .param("limit", MAX_IMPACTED_PAPERS + 1)
                .query((rs, rn) -> {
                    String intent = rs.getString("intent_type");
                    CitationStance stance = CitationStance.fromString(rs.getString("citation_stance"));
                    boolean critical = ("METHODOLOGY".equals(intent) || "RESULT".equals(intent))
                            && stance != CitationStance.CONTRASTING;
                    Integer year = rs.getObject("published_year", Integer.class);
                    return new RetractionImpactReport.ImpactedPaper(
                            rs.getLong("id"),
                            rs.getString("title"),
                            year != null ? year : 0,
                            VenueTier.valueOf(rs.getString("venue_tier")),
                            ReviewStatus.valueOf(rs.getString("review_status")),
                            rs.getInt("hop"),
                            intent,
                            stance,
                            rs.getBoolean("is_influential"),
                            critical
                    );
                })
                .list();

        boolean truncated = fetched.size() > MAX_IMPACTED_PAPERS;
        List<RetractionImpactReport.ImpactedPaper> papers = truncated
                ? fetched.subList(0, MAX_IMPACTED_PAPERS)
                : fetched;

        Map<Integer, Integer> countsByHop = new LinkedHashMap<>();
        int criticalCount = 0;
        for (RetractionImpactReport.ImpactedPaper item : papers) {
            countsByHop.merge(item.hop(), 1, Integer::sum);
            if (item.criticalDependency()) {
                criticalCount++;
            }
        }
        return Optional.of(new RetractionImpactReport(
                seed.id(), seed.title(), seed.status(), seed.retractionReason(), seed.retractionNoticeDoi(),
                safeHops, papers.size(), criticalCount, truncated, countsByHop, papers
        ));
    }

    private boolean isTimeout(Throwable ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof SQLException sqlEx && "57014".equals(sqlEx.getSQLState())) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private record SeedInfo(long id, String title, ReviewStatus status, String retractionReason, String retractionNoticeDoi) {}
}
