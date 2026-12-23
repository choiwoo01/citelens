/*
 * @citelens-id: CL-ING-AOU-005
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: SqlBatchBinder
 * @citelens-role: 다중 행 INSERT ... RETURNING SQL 생성 및 V5 신뢰성 컬럼 PreparedStatement 바인더
 * @citelens-reqs: FR-102, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-005.md
 * @citelens-depends-on: CL-PPR-DOM-011, CL-PPR-DOM-016
 */
package com.citelens.ingestion.adapter.out.persistence;

import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PaperSqlBatchBinder {
    private static final String INSERT_COLUMNS = """
            INSERT INTO papers (
                title, abstract_text, published_date, published_year, arxiv_version,
                venue_raw, venue_tier, categories, has_code, primary_repo_url,
                is_open_access, oa_pdf_url, oa_license, citation_count,
                influential_citation_count, citation_acceleration,
                domain_profile, primary_field, primary_subfield, topics,
                document_type, review_status, retraction_reason, retraction_notice_doi,
                fwci, cited_by_percentile, trust_signals
            ) VALUES """;

    private static final String ROW_PLACEHOLDERS =
            "(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,CAST(? AS jsonb))";

    private final ObjectMapper objectMapper;

    public PaperSqlBatchBinder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String buildMultiRowInsertSql(int rowCount) {
        StringBuilder sb = new StringBuilder(INSERT_COLUMNS);
        for (int i = 0; i < rowCount; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(ROW_PLACEHOLDERS);
        }
        sb.append(" RETURNING id");
        return sb.toString();
    }

    public int bindInsertRow(Connection con, PreparedStatement ps, int baseIdx, NormalizedPaperDraft d)
            throws SQLException {
        PaperIntegrityMetadata m = d.integrity();
        int i = baseIdx;
        ps.setString(i++, d.title());
        ps.setString(i++, d.abstractText());
        ps.setDate(i++, d.publishedDate() != null ? Date.valueOf(d.publishedDate()) : null);
        setNullableShort(ps, i++, d.publishedYear());
        setNullableShort(ps, i++, d.arxivVersion());
        ps.setString(i++, d.venueRaw());
        ps.setString(i++, d.venueTier().name());
        ps.setArray(i++, con.createArrayOf("text", d.categories().toArray(String[]::new)));
        ps.setBoolean(i++, d.hasCode());
        ps.setString(i++, d.primaryRepoUrl());
        ps.setBoolean(i++, d.isOpenAccess());
        ps.setString(i++, d.oaPdfUrl());
        ps.setString(i++, d.oaLicense());
        ps.setInt(i++, d.citationCount());
        ps.setInt(i++, d.influentialCitationCount());
        ps.setBigDecimal(i++, d.citationAcceleration());
        ps.setString(i++, m.domainProfile().name());
        ps.setString(i++, m.primaryField());
        ps.setString(i++, m.primarySubfield());
        ps.setArray(i++, con.createArrayOf("text", m.topics().toArray(String[]::new)));
        ps.setString(i++, m.documentType().name());
        ps.setString(i++, m.reviewStatus().name());
        ps.setString(i++, m.retractionReason());
        ps.setString(i++, m.retractionNoticeDoi());
        ps.setBigDecimal(i++, m.fwci());
        setNullableShort(ps, i++, m.citedByPercentile());
        ps.setString(i++, serializeTrustSignals(m));
        return i;
    }

    public void bindUpdateRow(PreparedStatement ps, long paperId, NormalizedPaperDraft d) throws SQLException {
        PaperIntegrityMetadata m = d.integrity();
        int i = 1;
        ps.setString(i++, d.abstractText());
        ps.setDate(i++, d.publishedDate() != null ? Date.valueOf(d.publishedDate()) : null);
        setNullableShort(ps, i++, d.publishedYear());
        setNullableShort(ps, i++, d.arxivVersion());
        ps.setString(i++, d.venueTier().name());
        ps.setString(i++, d.venueRaw());
        ps.setString(i++, d.venueTier().name());
        ps.setBoolean(i++, d.hasCode());
        ps.setString(i++, d.primaryRepoUrl());
        ps.setInt(i++, d.citationCount());
        ps.setInt(i++, d.influentialCitationCount());
        ps.setBigDecimal(i++, d.citationAcceleration());
        ps.setString(i++, m.domainProfile().name());
        ps.setString(i++, m.documentType().name());
        ps.setString(i++, m.reviewStatus().name());
        ps.setString(i++, m.reviewStatus().name());
        ps.setString(i++, m.reviewStatus().name());
        ps.setString(i++, m.retractionReason());
        ps.setString(i++, m.retractionNoticeDoi());
        ps.setBigDecimal(i++, m.fwci());
        setNullableShort(ps, i++, m.citedByPercentile());
        ps.setString(i++, serializeTrustSignals(m));
        ps.setLong(i, paperId);
    }

    public String serializeTrustSignals(PaperIntegrityMetadata meta) {
        try {
            return objectMapper.writeValueAsString(meta.trustSignals());
        } catch (Exception ex) {
            return "{}";
        }
    }

    private void setNullableShort(PreparedStatement ps, int idx, Integer val) throws SQLException {
        if (val != null) {
            ps.setShort(idx, val.shortValue());
        } else {
            ps.setNull(idx, Types.SMALLINT);
        }
    }

    public List<List<NormalizedPaperDraft>> partition(List<NormalizedPaperDraft> items, int chunkSize) {
        java.util.ArrayList<List<NormalizedPaperDraft>> chunks = new java.util.ArrayList<>();
        for (int i = 0; i < items.size(); i += chunkSize) {
            chunks.add(items.subList(i, Math.min(i + chunkSize, items.size())));
        }
        return chunks;
    }
}
