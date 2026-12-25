/*
 * @citelens-id: CL-FLT-AOU-004
 * @citelens-feature: filterassist
 * @citelens-layer: adapter-out
 * @citelens-pattern: RowMapper
 * @citelens-role: Dry-Run 샘플 논문 ResultSet을 PaperSummaryView로 명시적 매핑하는 행 매퍼
 * @citelens-reqs: FR-202, NFR-01
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-AOU-004.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-010, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-SHR-DOM-001
 */
package com.citelens.filterassist.adapter.out.persistence;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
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
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

@Component
public class DryRunPaperRowMapper implements RowMapper<PaperSummaryView> {

    @Override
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
                toList(rs.getArray("topics")),
                rs.getString("retraction_reason"),
                toList(rs.getArray("categories")),
                rs.getBoolean("has_code"),
                rs.getString("primary_repo_url"),
                rs.getBoolean("is_open_access"),
                rs.getInt("citation_count"),
                rs.getInt("influential_citation_count"),
                rs.getBigDecimal("citation_acceleration")
        );
    }

    private List<String> toList(Array sqlArray) throws SQLException {
        return sqlArray == null ? List.of() : Arrays.asList((String[]) sqlArray.getArray());
    }
}
