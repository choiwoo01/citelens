/*
 * @citelens-id: CL-PPR-AOU-005
 * @citelens-feature: paper
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRepositoryAdapter
 * @citelens-role: 단일 JDBC 커넥션 pg_try_advisory_lock 기반 Materialized View 무중단 리프레시 어댑터
 * @citelens-reqs: FR-101, NFR-08
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AOU-005.md
 * @citelens-depends-on: CL-PPR-POU-004
 * @citelens-db-tables: mv_paper_facet_stats, mv_citation_hub_stats
 */
package com.citelens.paper.adapter.out.persistence;

import com.citelens.paper.application.port.out.MaterializedViewRefreshPort;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcMaterializedViewRefreshAdapter implements MaterializedViewRefreshPort {
    private static final String LOCK_KEY = "citelens_mv_refresh";
    private static final List<String> VIEWS = List.of("mv_paper_facet_stats", "mv_citation_hub_stats");

    private final JdbcTemplate jdbcTemplate;

    public JdbcMaterializedViewRefreshAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<RefreshCounts> tryRefreshAllConcurrently() {
        return jdbcTemplate.execute((ConnectionCallback<Optional<RefreshCounts>>) this::refreshOnSingleConnection);
    }

    private Optional<RefreshCounts> refreshOnSingleConnection(Connection con) throws SQLException {
        boolean prevAutoCommit = con.getAutoCommit();
        boolean locked = false;
        try {
            if (!prevAutoCommit) {
                con.setAutoCommit(true);
            }
            locked = tryLock(con);
            if (!locked) {
                return Optional.empty();
            }
            try (Statement st = con.createStatement()) {
                st.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_paper_facet_stats");
                st.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_citation_hub_stats");
            }
            long facetRows = queryCount(con, "SELECT COUNT(*) FROM mv_paper_facet_stats");
            long hubRows = queryCount(con, "SELECT COUNT(*) FROM mv_citation_hub_stats");
            return Optional.of(new RefreshCounts(VIEWS, facetRows, hubRows));
        } finally {
            if (locked) {
                unlockQuietly(con);
            }
            if (!prevAutoCommit) {
                try {
                    con.setAutoCommit(false);
                } catch (SQLException ignored) {
                    // Connection pool will discard unhealthy connections on return.
                }
            }
        }
    }

    private boolean tryLock(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT pg_try_advisory_lock(hashtext(?))")) {
            ps.setString(1, LOCK_KEY);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private void unlockQuietly(Connection con) {
        try (PreparedStatement ps = con.prepareStatement("SELECT pg_advisory_unlock(hashtext(?))")) {
            ps.setString(1, LOCK_KEY);
            ps.executeQuery();
        } catch (SQLException ignored) {
            // Session-scoped lock releases automatically if connection closes.
        }
    }

    private long queryCount(Connection con, String sql) throws SQLException {
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}
