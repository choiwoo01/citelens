/*
 * @citelens-id: CL-LNS-POU-004
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: StrategyPort
 * @citelens-role: OA 본문 파서 전략 포트(Europe PMC JATS XML, GROBID TEI XML)
 * @citelens-reqs: FR-402, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-004.md
 * @citelens-depends-on: CL-LNS-DOM-006, CL-LNS-DOM-009
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.lens.domain.IndexedDocument;
import java.util.Optional;

public interface FullTextSourcePort {
    String sourceName();

    boolean supports(FullTextCandidate candidate);

    Optional<IndexedDocument> fetchIndexedFullText(FullTextCandidate candidate);
}
