/*
 * @citelens-id: CL-LNS-POU-006
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 외부 LLM(Gemini) Diff Lens 합의·상충·연구 공백 종합 포트
 * @citelens-reqs: FR-403, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-006.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-010
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.PaperLens;
import java.util.List;
import java.util.Map;

public interface DiffSynthesisLlmPort {
    String promptVersion();

    int schemaVersion();

    DiffLensComparison.DiffSynthesis synthesize(
            String comparisonHash,
            List<DiffLensComparison.PaperDescriptor> papers,
            Map<Long, PaperLens> lensesByPaper
    );
}
