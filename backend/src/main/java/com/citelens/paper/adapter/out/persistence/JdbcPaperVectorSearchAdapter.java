/*
 * @citelens-id: CL-PPR-AOU-003
 * @citelens-feature: paper
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcQueryAdapter
 * @citelens-role: pgvector Partial HNSW 코사인 거리 기반 Top-K 검색 및 임베딩 저장 어댑터
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AOU-003.md
 * @citelens-depends-on: CL-PPR-AOU-004, CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-DOM-019, CL-PPR-POU-003, CL-SHR-DOM-001
 * @citelens-db-tables: papers
 */
package com.citelens.paper.adapter.out.persistence;

import com.citelens.paper.application.port.out.PaperVectorSearchPort;
import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSummaryView;
import com.citelens.shared.domain.PaperId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcPaperVectorSearchAdapter implements PaperVectorSearchPort {
    private final JdbcClient jdbcClient;
    private final PaperFilterSqlBuilder sqlBuilder;

    public JdbcPaperVectorSearchAdapter(JdbcClient jdbcClient, PaperFilterSqlBuilder sqlBuilder) {
        this.jdbcClient = jdbcClient;
        this.sqlBuilder = sqlBuilder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaperSummaryView> searchByVector(
            PaperFilterCriteria criteria, EmbeddingVector queryVector, int topK
    ) {
        // SET LOCAL requires an active transaction (autocommit=true silently discards it, M-01).
        // pgvector 1.0.0 defaults hnsw.iterative_scan to strict_order; set relaxed_order explicitly.
        jdbcClient.sql("SET LOCAL hnsw.iterative_scan = relaxed_order").update();
        jdbcClient.sql("SET LOCAL hnsw.max_scan_tuples = 20000").update();

        StringBuilder sql = new StringBuilder(PaperFilterSqlBuilder.BASE_SELECT);
        sql.append(" AND embedding IS NOT NULL");
        Map<String, Object> params = new HashMap<>();
        sqlBuilder.appendIntegrityFilter(criteria, sql);
        sqlBuilder.appendMetadataFilters(criteria, sql, params);
        sql.append(" ORDER BY (embedding::halfvec(768)) <=> CAST(:queryEmbedding AS halfvec(768)) ASC LIMIT :topK");
        params.put("queryEmbedding", queryVector.toPgVectorLiteral());
        params.put("topK", topK);

        JdbcClient.StatementSpec spec = jdbcClient.sql(sql.toString());
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            spec = spec.param(entry.getKey(), entry.getValue());
        }
        return spec.query(sqlBuilder::mapRow).list();
    }

    @Override
    public void saveEmbedding(PaperId paperId, EmbeddingVector vector, String modelName) {
        jdbcClient.sql("""
                UPDATE papers
                SET embedding = CAST(:embedding AS vector),
                    embedding_model = :modelName
                WHERE id = :paperId
                """)
                .param("embedding", vector.toPgVectorLiteral())
                .param("modelName", modelName)
                .param("paperId", paperId.value())
                .update();
    }

    @Override
    public List<PaperEmbeddingTarget> findPapersMissingEmbedding(int limit) {
        return jdbcClient.sql("""
                SELECT id, title, abstract_text
                FROM papers
                WHERE merged_into_id IS NULL
                  AND embedding IS NULL
                  AND review_status <> 'EXCLUDED_NOISE'
                ORDER BY id ASC
                LIMIT :limit
                """)
                .param("limit", limit)
                .query((rs, rn) -> new PaperEmbeddingTarget(
                        new PaperId(rs.getLong("id")),
                        rs.getString("title"),
                        rs.getString("abstract_text")
                ))
                .list();
    }

    @Override
    public Optional<PaperEmbeddingTarget> findPaperMissingEmbedding(PaperId paperId) {
        return jdbcClient.sql("""
                SELECT id, title, abstract_text
                FROM papers
                WHERE id = :paperId
                  AND merged_into_id IS NULL
                  AND embedding IS NULL
                  AND review_status <> 'EXCLUDED_NOISE'
                LIMIT 1
                """)
                .param("paperId", paperId.value())
                .query((rs, rn) -> new PaperEmbeddingTarget(
                        new PaperId(rs.getLong("id")),
                        rs.getString("title"),
                        rs.getString("abstract_text")
                ))
                .optional();
    }

    @Override
    public int countMissingEmbeddings() {
        Integer count = jdbcClient.sql("""
                SELECT COUNT(*)
                FROM papers
                WHERE merged_into_id IS NULL
                  AND embedding IS NULL
                  AND review_status <> 'EXCLUDED_NOISE'
                """)
                .query(Integer.class)
                .single();
        return count == null ? 0 : count;
    }
}
