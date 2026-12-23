/*
 * @citelens-id: CL-FLT-AOU-002
 * @citelens-feature: filterassist
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcQueryAdapter
 * @citelens-role: statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터
 * @citelens-reqs: FR-202, NFR-01, NFR-04
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-AOU-002.md
 * @citelens-depends-on: CL-FLT-DOM-002, CL-FLT-DOM-003, CL-FLT-DOM-005, CL-FLT-POU-002, CL-PPR-DOM-004, CL-PPR-DOM-007, CL-PPR-DOM-010, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-SHR-CFG-003, CL-SHR-DOM-001
 * @citelens-db-tables: papers
 */
package com.citelens.filterassist.adapter.out.persistence;

import com.citelens.filterassist.application.port.out.FilterDryRunPort;
import com.citelens.filterassist.domain.CountMode;
import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.PaperSummaryView;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.PaperId;
import java.sql.Array;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcFilterDryRunAdapter implements FilterDryRunPort {
    private static final Logger log = LoggerFactory.getLogger(JdbcFilterDryRunAdapter.class);
    private static final int CAP_LIMIT = 1000;
    private static final int FETCH_CAP = CAP_LIMIT + 1;

    private final JdbcClient jdbcClient;
    private final CiteLensRuntimeProperties properties;

    public JdbcFilterDryRunAdapter(JdbcClient jdbcClient, CiteLensRuntimeProperties properties) {
        this.jdbcClient = jdbcClient;
        this.properties = properties;
    }

    @Override
    @Transactional(readOnly = true)
    public FilterAssistPreview.DryRunMetrics executeDryRun(
            FilterPresetAst criteria,
            DomainProfile domainProfile,
            boolean peerReviewedOnly
    ) {
        int timeoutMs = Math.max(50, Math.min(5_000, properties.dryRun().statementTimeoutMs()));
        jdbcClient.sql("SET LOCAL statement_timeout = " + timeoutMs).update();
        try {
            Map<String, Object> params = new HashMap<>();
            StringBuilder where = buildMatchWhere(criteria, domainProfile, peerReviewedOnly, params);
            List<FilterAssistPreview.YearlyCount> yearly = queryYearly(where, params);
            int total = yearly.stream().mapToInt(FilterAssistPreview.YearlyCount::count).sum();
            boolean capped = total > CAP_LIMIT;
            int estimated = capped ? CAP_LIMIT : total;
            CountMode mode = capped ? CountMode.CAPPED : CountMode.EXACT;

            ExcludedCounts excluded = queryExcludedCounts(criteria, domainProfile, peerReviewedOnly);
            List<PaperSummaryView> samples = estimated == 0 ? List.of() : querySamples(where, params, criteria.sortBy());
            return new FilterAssistPreview.DryRunMetrics(
                    estimated, excluded.preprint(), excluded.retracted(), mode, false, yearly, samples
            );
        } catch (DataAccessException ex) {
            if (isTimeout(ex)) {
                log.warn("Dry-Run query timed out after {}ms; returning APPROXIMATE fallback", timeoutMs);
                int approx = queryApproximateTotal();
                return new FilterAssistPreview.DryRunMetrics(approx, 0, 0, CountMode.APPROXIMATE, false, List.of(), List.of());
            }
            throw ex;
        }
    }

    private StringBuilder buildMatchWhere(
            FilterPresetAst c,
            DomainProfile profile,
            boolean peerReviewedOnly,
            Map<String, Object> params
    ) {
        StringBuilder sql = new StringBuilder(" WHERE merged_into_id IS NULL");
        if (peerReviewedOnly) {
            sql.append(" AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')");
        } else {
            sql.append(" AND review_status NOT IN ('RETRACTED', 'EXCLUDED_NOISE')");
        }
        appendCommonFilters(c, profile, sql, params, true);
        return sql;
    }

    private void appendCommonFilters(
            FilterPresetAst c,
            DomainProfile profile,
            StringBuilder sql,
            Map<String, Object> params,
            boolean includeStrictCriteria
    ) {
        if (profile != null) {
            sql.append(" AND domain_profile = :domainProfile");
            params.put("domainProfile", profile.name());
        }
        if (!c.keywords().isEmpty()) {
            sql.append(" AND search_vector @@ (");
            for (int i = 0; i < c.keywords().size(); i++) {
                if (i > 0) {
                    sql.append(" || ");
                }
                sql.append("plainto_tsquery('english', :kw").append(i).append(")");
                params.put("kw" + i, c.keywords().get(i));
            }
            sql.append(")");
        }
        if (!c.categories().isEmpty()) {
            sql.append(" AND categories && string_to_array(:categoriesCsv, ',')");
            params.put("categoriesCsv", String.join(",", c.categories()));
        }
        if (c.yearFrom() != null) {
            sql.append(" AND published_year >= :yearFrom");
            params.put("yearFrom", c.yearFrom());
        }
        if (c.yearTo() != null) {
            sql.append(" AND published_year <= :yearTo");
            params.put("yearTo", c.yearTo());
        }
        if (!includeStrictCriteria) {
            return;
        }
        if (!c.venueTiers().isEmpty()) {
            sql.append(" AND venue_tier = ANY(string_to_array(:tiersCsv, ','))");
            params.put("tiersCsv", String.join(",", c.venueTiers().stream().map(Enum::name).toList()));
        }
        if (Boolean.TRUE.equals(c.hasCode())) {
            sql.append(" AND has_code = TRUE");
        }
        if (c.minCitations() > 0) {
            sql.append(" AND citation_count >= :minCitations");
            params.put("minCitations", c.minCitations());
        }
    }

    private List<FilterAssistPreview.YearlyCount> queryYearly(StringBuilder where, Map<String, Object> params) {
        String sql = "WITH matched AS (SELECT published_year FROM papers" + where + " LIMIT " + FETCH_CAP
                + ") SELECT published_year, COUNT(*) AS cnt FROM matched GROUP BY published_year ORDER BY published_year ASC";
        return bind(sql, params)
                .query((rs, rowNum) -> new FilterAssistPreview.YearlyCount(rs.getInt("published_year"), rs.getInt("cnt")))
                .list();
    }

    private ExcludedCounts queryExcludedCounts(FilterPresetAst c, DomainProfile profile, boolean peerReviewedOnly) {
        Map<String, Object> params = new HashMap<>();
        StringBuilder sql = new StringBuilder("WITH excluded AS (SELECT review_status FROM papers WHERE merged_into_id IS NULL");
        sql.append(" AND review_status IN ('PREPRINT', 'RETRACTED')");
        appendCommonFilters(c, profile, sql, params, false);
        sql.append(" LIMIT ").append(FETCH_CAP).append(") SELECT ");
        sql.append("COUNT(*) FILTER (WHERE review_status = 'PREPRINT') AS preprint_cnt, ");
        sql.append("COUNT(*) FILTER (WHERE review_status = 'RETRACTED') AS retracted_cnt FROM excluded");
        return bind(sql.toString(), params)
                .query((rs, rowNum) -> new ExcludedCounts(
                        peerReviewedOnly ? rs.getInt("preprint_cnt") : 0,
                        rs.getInt("retracted_cnt")
                ))
                .single();
    }

    private List<PaperSummaryView> querySamples(StringBuilder where, Map<String, Object> params, PaperSortBy sortBy) {
        String sql = """
                SELECT id, title, published_date, published_year, venue_raw, venue_tier,
                       domain_profile, document_type, review_status, fwci, cited_by_percentile,
                       topics, retraction_reason, categories, has_code, primary_repo_url,
                       is_open_access, citation_count, influential_citation_count, citation_acceleration
                FROM papers""" + where + " ORDER BY " + orderByClause(sortBy) + " LIMIT 2";
        return bind(sql, params).query(this::mapRow).list();
    }

    private int queryApproximateTotal() {
        Integer est = jdbcClient.sql("SELECT GREATEST(reltuples, 0)::int FROM pg_class WHERE relname = 'papers'")
                .query(Integer.class)
                .optional()
                .orElse(0);
        return est == null ? 0 : Math.max(0, est);
    }

    private JdbcClient.StatementSpec bind(String sql, Map<String, Object> params) {
        JdbcClient.StatementSpec spec = jdbcClient.sql(sql);
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            spec = spec.param(entry.getKey(), entry.getValue());
        }
        return spec;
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
                new PaperId(rs.getLong("id")), rs.getString("title"),
                pubDate != null ? pubDate.toLocalDate() : null, rs.getInt("published_year"),
                rs.getString("venue_raw"), VenueTier.valueOf(rs.getString("venue_tier")),
                DomainProfile.valueOf(rs.getString("domain_profile")),
                DocumentType.valueOf(rs.getString("document_type")),
                ReviewStatus.valueOf(rs.getString("review_status")),
                rs.getBigDecimal("fwci"), pct, toList(rs.getArray("topics")),
                rs.getString("retraction_reason"), toList(rs.getArray("categories")),
                rs.getBoolean("has_code"), rs.getString("primary_repo_url"),
                rs.getBoolean("is_open_access"), rs.getInt("citation_count"),
                rs.getInt("influential_citation_count"), rs.getBigDecimal("citation_acceleration")
        );
    }

    private List<String> toList(Array sqlArray) throws SQLException {
        return sqlArray == null ? List.of() : Arrays.asList((String[]) sqlArray.getArray());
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

    private record ExcludedCounts(int preprint, int retracted) {}
}
