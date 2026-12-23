/*
 * @citelens-id: CL-PPR-AOU-001
 * @citelens-feature: paper
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcQueryAdapter
 * @citelens-role: 동료심사 Partial Index·FWCI·Topics 및 Keyset 커서 기반 명시적 SQL 검색 어댑터
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AOU-001.md
 * @citelens-depends-on: CL-PPR-AOU-004, CL-PPR-DOM-007, CL-PPR-DOM-008, CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-POU-001
 * @citelens-db-tables: papers
 */
package com.citelens.paper.adapter.out.persistence;

import com.citelens.paper.application.port.out.PaperSearchQueryPort;
import com.citelens.paper.domain.KeysetCursor;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.PaperSummaryView;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPaperSearchAdapter implements PaperSearchQueryPort {
    private final JdbcClient jdbcClient;
    private final PaperFilterSqlBuilder sqlBuilder;

    public JdbcPaperSearchAdapter(JdbcClient jdbcClient, PaperFilterSqlBuilder sqlBuilder) {
        this.jdbcClient = jdbcClient;
        this.sqlBuilder = sqlBuilder;
    }

    @Override
    public List<PaperSummaryView> search(PaperFilterCriteria criteria, int fetchLimit) {
        StringBuilder sql = new StringBuilder(PaperFilterSqlBuilder.BASE_SELECT);
        Map<String, Object> params = new HashMap<>();
        sqlBuilder.appendIntegrityFilter(criteria, sql);
        sqlBuilder.appendTextQueryFilter(criteria, sql, params);
        sqlBuilder.appendMetadataFilters(criteria, sql, params);
        appendCursorCondition(criteria, sql, params);
        sql.append(" ORDER BY ").append(orderByClause(criteria.sortBy())).append(" LIMIT :fetchLimit");
        params.put("fetchLimit", fetchLimit);

        JdbcClient.StatementSpec spec = jdbcClient.sql(sql.toString());
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            spec = spec.param(entry.getKey(), entry.getValue());
        }
        return spec.query(sqlBuilder::mapRow).list();
    }

    private void appendCursorCondition(PaperFilterCriteria c, StringBuilder sql, Map<String, Object> params) {
        KeysetCursor cursor = c.cursor();
        if (cursor == null) {
            return;
        }
        params.put("cursorId", cursor.paperId());
        switch (c.sortBy()) {
            case CITATION_COUNT -> {
                sql.append(" AND (citation_count, id) < (:cursorVal, :cursorId)");
                params.put("cursorVal", Integer.parseInt(cursor.sortValue()));
            }
            case INFLUENTIAL_CITATIONS -> {
                sql.append(" AND (influential_citation_count, id) < (:cursorVal, :cursorId)");
                params.put("cursorVal", Integer.parseInt(cursor.sortValue()));
            }
            case CITATION_ACCELERATION -> {
                sql.append(" AND (citation_acceleration, id) < (:cursorVal, :cursorId)");
                params.put("cursorVal", new BigDecimal(cursor.sortValue()));
            }
            case PUBLISHED_DATE -> {
                sql.append(" AND (COALESCE(published_date, DATE '1900-01-01'), id) < (:cursorVal, :cursorId)");
                params.put("cursorVal", LocalDate.parse(cursor.sortValue()));
            }
            case FWCI -> {
                sql.append(" AND (COALESCE(fwci, -1.0), id) < (:cursorVal, :cursorId)");
                params.put("cursorVal", new BigDecimal(cursor.sortValue()));
            }
        }
    }

    private String orderByClause(PaperSortBy sortBy) {
        return switch (sortBy) {
            case CITATION_COUNT -> "citation_count DESC, id DESC";
            case INFLUENTIAL_CITATIONS -> "influential_citation_count DESC, id DESC";
            case CITATION_ACCELERATION -> "citation_acceleration DESC, id DESC";
            case PUBLISHED_DATE -> "COALESCE(published_date, DATE '1900-01-01') DESC, id DESC";
            case FWCI -> "COALESCE(fwci, -1.0) DESC, id DESC";
        };
    }
}
