/*
 * @citelens-id: CL-TRE-AOU-003
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcQueryAdapter
 * @citelens-role: statement_timeout(400ms) 가드 기반 Co-citation·Bibliographic Coupling 연관 논문 어댑터
 * @citelens-reqs: FR-304, NFR-02, NFR-05
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AOU-003.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-014, CL-SHR-DOM-001, CL-TRE-DOM-011, CL-TRE-POU-003
 * @citelens-db-tables: papers, citation_edges
 */
package com.citelens.dependencytree.adapter.out.persistence;

import com.citelens.dependencytree.application.port.out.RelatedWorksQueryPort;
import com.citelens.dependencytree.domain.RelatedWorksResult;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.PaperId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Repository
public class JdbcRelatedWorksAdapter implements RelatedWorksQueryPort {
    private static final Logger log = LoggerFactory.getLogger(JdbcRelatedWorksAdapter.class);
    private static final int STATEMENT_TIMEOUT_MS = 400;

    private static final String PRIOR_WORKS_SQL = """
            WITH peer_citers AS (
                SELECT citing_paper_id
                FROM citation_edges
                WHERE cited_paper_id = :seedId
                ORDER BY base_edge_score DESC, citing_paper_id ASC
                LIMIT 50
            ),
            ranked AS (
                SELECT e.cited_paper_id AS paper_id,
                       COUNT(DISTINCT e.citing_paper_id)::int AS shared_cnt
                FROM peer_citers pc
                JOIN citation_edges e ON e.citing_paper_id = pc.citing_paper_id
                WHERE e.cited_paper_id <> :seedId
                GROUP BY e.cited_paper_id
            )
            SELECT p.id, p.title, p.published_year, p.venue_tier, p.review_status,
                   r.shared_cnt, p.citation_count, p.fwci
            FROM ranked r
            JOIN papers p ON p.id = r.paper_id
            WHERE p.merged_into_id IS NULL
              AND p.review_status NOT IN ('RETRACTED', 'EXCLUDED_NOISE')
            ORDER BY r.shared_cnt DESC, p.citation_count DESC, p.id ASC
            LIMIT :limit
            """;

    private static final String DERIVATIVE_WORKS_SQL = """
            WITH seed_refs AS (
                SELECT cited_paper_id
                FROM citation_edges
                WHERE citing_paper_id = :seedId
                ORDER BY base_edge_score DESC, cited_paper_id ASC
                LIMIT 50
            ),
            ranked AS (
                SELECT e.citing_paper_id AS paper_id,
                       COUNT(DISTINCT e.cited_paper_id)::int AS shared_cnt
                FROM seed_refs sr
                JOIN citation_edges e ON e.cited_paper_id = sr.cited_paper_id
                WHERE e.citing_paper_id <> :seedId
                GROUP BY e.citing_paper_id
            )
            SELECT p.id, p.title, p.published_year, p.venue_tier, p.review_status,
                   r.shared_cnt, p.citation_count, p.fwci
            FROM ranked r
            JOIN papers p ON p.id = r.paper_id
            WHERE p.merged_into_id IS NULL
              AND p.review_status NOT IN ('RETRACTED', 'EXCLUDED_NOISE')
            ORDER BY r.shared_cnt DESC, p.citation_count DESC, p.id ASC
            LIMIT :limit
            """;

    private final JdbcClient jdbcClient;
    private final TransactionTemplate readOnlyTxTemplate;

    public JdbcRelatedWorksAdapter(JdbcClient jdbcClient, PlatformTransactionManager transactionManager) {
        this.jdbcClient = jdbcClient;
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setReadOnly(true);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.readOnlyTxTemplate = template;
    }

    @Override
    public Optional<RelatedWorksResult> findRelatedWorks(PaperId seedPaperId, int limit) {
        int safeLimit = Math.max(1, Math.min(15, limit));
        long seedId = seedPaperId.value();
        try {
            return readOnlyTxTemplate.execute(status -> runTimedQuery(seedId, safeLimit));
        } catch (DataAccessException ex) {
            if (isTimeout(ex)) {
                log.warn("Related works query timed out after {}ms for seed={}; returning degraded fallback",
                        STATEMENT_TIMEOUT_MS, seedId);
                return Optional.of(RelatedWorksResult.timedOutFallback(seedId));
            }
            throw ex;
        }
    }

    private Optional<RelatedWorksResult> runTimedQuery(long seedId, int limit) {
        long deadlineNanos = System.nanoTime() + (STATEMENT_TIMEOUT_MS * 1_000_000L);
        jdbcClient.sql("SET LOCAL statement_timeout = " + STATEMENT_TIMEOUT_MS).update();
        boolean exists = jdbcClient.sql("SELECT EXISTS(SELECT 1 FROM papers WHERE id = :seedId AND merged_into_id IS NULL)")
                .param("seedId", seedId)
                .query(Boolean.class)
                .single();
        if (!exists) {
            return Optional.empty();
        }
        int remainingBeforePrior = remainingMs(deadlineNanos);
        if (remainingBeforePrior <= 10) {
            return Optional.of(RelatedWorksResult.timedOutFallback(seedId));
        }
        jdbcClient.sql("SET LOCAL statement_timeout = " + remainingBeforePrior).update();
        List<RelatedWorksResult.RelatedWorkItem> priors = jdbcClient.sql(PRIOR_WORKS_SQL)
                .param("seedId", seedId)
                .param("limit", limit)
                .query(this::mapItem)
                .list();
        int remainingBeforeDeriv = remainingMs(deadlineNanos);
        if (remainingBeforeDeriv <= 10) {
            return Optional.of(RelatedWorksResult.timedOutFallback(seedId));
        }
        jdbcClient.sql("SET LOCAL statement_timeout = " + remainingBeforeDeriv).update();
        List<RelatedWorksResult.RelatedWorkItem> derivatives = jdbcClient.sql(DERIVATIVE_WORKS_SQL)
                .param("seedId", seedId)
                .param("limit", limit)
                .query(this::mapItem)
                .list();
        return Optional.of(new RelatedWorksResult(seedId, priors, derivatives, false, false));
    }

    private int remainingMs(long deadlineNanos) {
        return (int) Math.max(0L, (deadlineNanos - System.nanoTime()) / 1_000_000L);
    }

    private RelatedWorksResult.RelatedWorkItem mapItem(ResultSet rs, int rowNum) throws SQLException {
        Integer year = rs.getObject("published_year", Integer.class);
        return new RelatedWorksResult.RelatedWorkItem(
                rs.getLong("id"),
                rs.getString("title"),
                year != null ? year : 0,
                VenueTier.valueOf(rs.getString("venue_tier")),
                ReviewStatus.valueOf(rs.getString("review_status")),
                rs.getInt("shared_cnt"),
                rs.getInt("citation_count"),
                rs.getBigDecimal("fwci")
        );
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
}
