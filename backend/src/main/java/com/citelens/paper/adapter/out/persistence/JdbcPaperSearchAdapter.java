/*
 * @citelens-id: CL-PPR-AOU-001
 * @citelens-feature: paper
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcQueryAdapter
 * @citelens-role: 동료심사 Partial Index·FWCI·Topics 및 Keyset 커서 기반 명시적 SQL 검색 어댑터
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AOU-001.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-007, CL-PPR-DOM-008, CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-PPR-POU-001, CL-SHR-DOM-001
 * @citelens-db-tables: papers
 */
package com.citelens.paper.adapter.out.persistence;

import com.citelens.paper.application.port.out.PaperSearchQueryPort;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.KeysetCursor;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.PaperSummaryView;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.PaperId;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPaperSearchAdapter implements PaperSearchQueryPort {
    private final JdbcClient jdbcClient;

    public JdbcPaperSearchAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<PaperSummaryView> search(PaperFilterCriteria criteria, int fetchLimit) {
        StringBuilder sql = new StringBuilder("""
                SELECT id, title, published_date, published_year, venue_raw, venue_tier,
                       domain_profile, document_type, review_status, fwci, cited_by_percentile,
                       topics, retraction_reason, categories, has_code, primary_repo_url,
                       is_open_access, citation_count, influential_citation_count, citation_acceleration
                FROM papers
                WHERE merged_into_id IS NULL
                """);
        Map<String, Object> params = new HashMap<>();
        appendIntegrityFilter(criteria, sql);
        appendFilters(criteria, sql, params);
        appendCursorCondition(criteria, sql, params);
        sql.append(" ORDER BY ").append(orderByClause(criteria.sortBy())).append(" LIMIT :fetchLimit");
        params.put("fetchLimit", fetchLimit);

        JdbcClient.StatementSpec spec = jdbcClient.sql(sql.toString());
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            spec = spec.param(entry.getKey(), entry.getValue());
        }
        return spec.query(this::mapRow).list();
    }

    private void appendIntegrityFilter(PaperFilterCriteria c, StringBuilder sql) {
        if (c.peerReviewedOnly() && c.excludeRetracted()) {
            sql.append(" AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')");
        } else if (c.peerReviewedOnly()) {
            sql.append(" AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED', 'CONCERN_FLAGGED')");
        } else if (c.excludeRetracted()) {
            sql.append(" AND review_status NOT IN ('RETRACTED', 'EXCLUDED_NOISE')");
        } else {
            sql.append(" AND review_status <> 'EXCLUDED_NOISE'");
        }
    }

    private void appendFilters(PaperFilterCriteria c, StringBuilder sql, Map<String, Object> params) {
        if (c.query() != null && !c.query().isBlank()) {
            sql.append(" AND (search_vector @@ plainto_tsquery('english', :query) OR title % :query)");
            params.put("query", c.query().trim());
        }
        if (c.domainProfile() != null) {
            sql.append(" AND domain_profile = :domainProfile");
            params.put("domainProfile", c.domainProfile().name());
        }
        if (!c.categories().isEmpty()) {
            sql.append(" AND categories && string_to_array(:categoriesCsv, ',')");
            params.put("categoriesCsv", String.join(",", c.categories()));
        }
        if (!c.topics().isEmpty()) {
            sql.append(" AND topics && string_to_array(:topicsCsv, ',')");
            params.put("topicsCsv", String.join(",", c.topics()));
        }
        if (!c.venueTiers().isEmpty()) {
            sql.append(" AND venue_tier = ANY(string_to_array(:tiersCsv, ','))");
            params.put("tiersCsv", String.join(",", c.venueTiers().stream().map(Enum::name).toList()));
        }
        if (!c.documentTypes().isEmpty()) {
            sql.append(" AND document_type = ANY(string_to_array(:docTypesCsv, ','))");
            params.put("docTypesCsv", String.join(",", c.documentTypes().stream().map(Enum::name).toList()));
        }
        appendNumericAndYearFilters(c, sql, params);
    }

    private void appendNumericAndYearFilters(PaperFilterCriteria c, StringBuilder sql, Map<String, Object> params) {
        if (c.yearFrom() != null) {
            sql.append(" AND published_year >= :yearFrom");
            params.put("yearFrom", c.yearFrom());
        }
        if (c.yearTo() != null) {
            sql.append(" AND published_year <= :yearTo");
            params.put("yearTo", c.yearTo());
        }
        if (Boolean.TRUE.equals(c.hasCode())) {
            sql.append(" AND has_code = TRUE");
        }
        if (c.minCitations() != null && c.minCitations() > 0) {
            sql.append(" AND citation_count >= :minCitations");
            params.put("minCitations", c.minCitations());
        }
        if (c.minFwci() != null) {
            sql.append(" AND fwci >= :minFwci");
            params.put("minFwci", c.minFwci());
        }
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

    private PaperSummaryView mapRow(ResultSet rs, int rowNum) throws SQLException {
        Date pubDate = rs.getDate("published_date");
        int pctRaw = rs.getInt("cited_by_percentile");
        Integer pct = rs.wasNull() ? null : pctRaw;
        return new PaperSummaryView(
                new PaperId(rs.getLong("id")),
                rs.getString("title"),
                pubDate != null ? pubDate.toLocalDate() : null,
                rs.getInt("published_year"),
                rs.getString("venue_raw"),
                VenueTier.valueOf(rs.getString("venue_tier")),
                DomainProfile.valueOf(rs.getString("domain_profile")),
                DocumentType.valueOf(rs.getString("document_type")),
                ReviewStatus.valueOf(rs.getString("review_status")),
                rs.getBigDecimal("fwci"),
                pct,
                toStringList(rs.getArray("topics")),
                rs.getString("retraction_reason"),
                toStringList(rs.getArray("categories")),
                rs.getBoolean("has_code"),
                rs.getString("primary_repo_url"),
                rs.getBoolean("is_open_access"),
                rs.getInt("citation_count"),
                rs.getInt("influential_citation_count"),
                rs.getBigDecimal("citation_acceleration")
        );
    }

    private List<String> toStringList(Array sqlArray) throws SQLException {
        return sqlArray == null ? List.of() : Arrays.asList((String[]) sqlArray.getArray());
    }
}
