/*
 * @citelens-id: CL-PPR-AOU-004
 * @citelens-feature: paper
 * @citelens-layer: adapter-out
 * @citelens-pattern: SqlBuilderHelper
 * @citelens-role: 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AOU-004.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-SHR-DOM-001
 * @citelens-db-tables: papers
 */
package com.citelens.paper.adapter.out.persistence;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSummaryView;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.PaperId;
import java.sql.Array;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PaperFilterSqlBuilder {
    public static final String BASE_SELECT = """
            SELECT id, title, published_date, published_year, venue_raw, venue_tier,
                   domain_profile, document_type, review_status, fwci, cited_by_percentile,
                   topics, retraction_reason, categories, has_code, primary_repo_url,
                   is_open_access, citation_count, influential_citation_count, citation_acceleration
            FROM papers
            WHERE merged_into_id IS NULL
            """;

    public void appendIntegrityFilter(PaperFilterCriteria c, StringBuilder sql) {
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

    public void appendTextQueryFilter(PaperFilterCriteria c, StringBuilder sql, Map<String, Object> params) {
        if (c.query() != null && !c.query().isBlank()) {
            sql.append(" AND (search_vector @@ plainto_tsquery('english', :query) OR title % :query)");
            params.put("query", c.query().trim());
        }
    }

    public void appendMetadataFilters(PaperFilterCriteria c, StringBuilder sql, Map<String, Object> params) {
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

    public PaperSummaryView mapRow(ResultSet rs, int rowNum) throws SQLException {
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
