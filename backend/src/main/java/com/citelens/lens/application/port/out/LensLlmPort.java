/*
 * @citelens-id: CL-LNS-POU-003
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 외부 LLM(Gemini) 5축 저자 관점 추출 및 단일 축 재시도 포트
 * @citelens-reqs: FR-401, FR-402, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-003.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004, CL-LNS-DOM-005, CL-LNS-DOM-006
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.IndexedDocument;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperAbstractSnapshot;
import com.citelens.lens.domain.PaperLens;

public interface LensLlmPort {
    PaperLens extractAbstractLens(PaperAbstractSnapshot snapshot, int schemaVersion, String promptVersion);

    PaperLens extractDocumentLens(IndexedDocument doc, int schemaVersion, String promptVersion);

    PaperLens.AxisContent retryAxis(
            IndexedDocument doc,
            LensAxisType axis,
            String failureReason,
            int schemaVersion,
            String promptVersion
    );
}
