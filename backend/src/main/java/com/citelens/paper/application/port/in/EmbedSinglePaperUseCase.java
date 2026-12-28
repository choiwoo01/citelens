/*
 * @citelens-id: CL-PPR-PIN-004
 * @citelens-feature: paper
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 단일 논문 미생성 pgvector 임베딩 생성 인바운드 포트(타 Feature 공개 경계)
 * @citelens-reqs: FR-103, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-PIN-004.md
 * @citelens-depends-on: CL-SHR-DOM-001
 */
package com.citelens.paper.application.port.in;

import com.citelens.shared.domain.PaperId;

public interface EmbedSinglePaperUseCase {
    boolean embedIfMissing(PaperId paperId);
}
