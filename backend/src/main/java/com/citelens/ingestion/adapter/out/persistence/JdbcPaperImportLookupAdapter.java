/*
 * @citelens-id: CL-ING-AOU-019
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcQueryAdapter
 * @citelens-role: 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터
 * @citelens-reqs: FR-103
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-019.md
 * @citelens-depends-on: CL-ING-DOM-006, CL-ING-POU-008, CL-PPR-DOM-003, CL-PPR-DOM-004, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014
 * @citelens-db-tables: papers, paper_external_ids, paper_authors
 */
package com.citelens.ingestion.adapter.out.persistence;

import com.citelens.ingestion.application.port.out.PaperImportLookupPort;
import com.citelens.ingestion.domain.ImportedPaperSummary;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPaperImportLookupAdapter implements PaperImportLookupPort {
    private static final String SUMMARY_SELECT = """
            SELECT p.id, p.title, p.published_year, p.venue_tier, p.domain_profile,
                   p.document_type, p.review_status, p.citation_count,
                   (SELECT COUNT(*) FROM paper_authors pa WHERE pa.paper_id = p.id) AS authors_count,
                   (p.embedding IS NOT NULL) AS has_embedding
            FROM papers p
            """;

    private final JdbcClient jdbcClient;

    public JdbcPaperImportLookupAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<ImportedPaperSummary> findExistingByExternalId(ExternalIdType idType, String externalId) {
        String sql = idType == ExternalIdType.DOI
                ? SUMMARY_SELECT
                        + " JOIN paper_external_ids e ON COALESCE("
                        + "(SELECT m.merged_into_id FROM papers m WHERE m.id = e.paper_id), e.paper_id) = p.id"
                        + " WHERE e.id_type = 'DOI' AND lower(e.external_id) = lower(:extId) LIMIT 1"
                : SUMMARY_SELECT
                        + " JOIN paper_external_ids e ON COALESCE("
                        + "(SELECT m.merged_into_id FROM papers m WHERE m.id = e.paper_id), e.paper_id) = p.id"
                        + " WHERE e.id_type = :idType AND e.external_id = :extId LIMIT 1";
        JdbcClient.StatementSpec spec = jdbcClient.sql(sql).param("extId", externalId);
        if (idType != ExternalIdType.DOI) {
            spec = spec.param("idType", idType.name());
        }
        return spec.query((rs, rn) -> mapSummary(rs, idType.name(), externalId)).optional();
    }

    @Override
    public Optional<Long> findPaperIdByExternalIds(Map<ExternalIdType, String> externalIds) {
        if (externalIds == null || externalIds.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<ExternalIdType, String> e : externalIds.entrySet()) {
            String sql = e.getKey() == ExternalIdType.DOI
                    ? "SELECT COALESCE(p.merged_into_id, p.id) FROM paper_external_ids e "
                            + "JOIN papers p ON p.id = e.paper_id "
                            + "WHERE e.id_type = 'DOI' AND lower(e.external_id) = lower(:extId) LIMIT 1"
                    : "SELECT COALESCE(p.merged_into_id, p.id) FROM paper_external_ids e "
                            + "JOIN papers p ON p.id = e.paper_id "
                            + "WHERE e.id_type = :idType AND e.external_id = :extId LIMIT 1";
            JdbcClient.StatementSpec spec = jdbcClient.sql(sql).param("extId", e.getValue());
            if (e.getKey() != ExternalIdType.DOI) {
                spec = spec.param("idType", e.getKey().name());
            }
            Optional<Long> found = spec.query(Long.class).optional();
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<ImportedPaperSummary> findSummaryByPaperId(long paperId) {
        return jdbcClient.sql(SUMMARY_SELECT + " WHERE p.id = :paperId LIMIT 1")
                .param("paperId", paperId)
                .query((rs, rn) -> mapSummary(rs, "", ""))
                .optional();
    }

    private ImportedPaperSummary mapSummary(ResultSet rs, String idType, String normalizedId) throws SQLException {
        int yr = rs.getInt("published_year");
        Integer year = rs.wasNull() ? null : yr;
        return new ImportedPaperSummary(
                rs.getLong("id"), false, idType, normalizedId,
                rs.getString("title"), year,
                VenueTier.valueOf(rs.getString("venue_tier")),
                DomainProfile.valueOf(rs.getString("domain_profile")),
                DocumentType.valueOf(rs.getString("document_type")),
                ReviewStatus.valueOf(rs.getString("review_status")),
                rs.getInt("citation_count"),
                rs.getInt("authors_count"),
                rs.getBoolean("has_embedding")
        );
    }
}
