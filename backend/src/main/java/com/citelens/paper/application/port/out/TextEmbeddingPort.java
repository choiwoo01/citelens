/*
 * @citelens-id: CL-PPR-POU-002
 * @citelens-feature: paper
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 질의·문서 텍스트를 768차원 임베딩 벡터로 변환하는 아웃바운드 포트
 * @citelens-reqs: FR-101, NFR-05
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-POU-002.md
 * @citelens-depends-on: CL-PPR-DOM-019
 */
package com.citelens.paper.application.port.out;

import com.citelens.paper.domain.EmbeddingVector;
import java.util.Optional;

public interface TextEmbeddingPort {
    Optional<EmbeddingVector> embedQuery(String text);

    Optional<EmbeddingVector> embedDocument(String title, String abstractText);
}
