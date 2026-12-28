/*
 * @citelens-id: CL-LNS-PIN-004
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 다중 논문 5축 비교 매트릭스 및 종합(합의/상충/연구 공백) 유스케이스 인바운드 포트
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-004.md
 * @citelens-depends-on: CL-LNS-DOM-010
 */
package com.citelens.lens.application.port.in;

import com.citelens.lens.domain.DiffLensComparison;
import java.util.List;

public interface ComparePaperLensesUseCase {
    record Command(List<Long> paperIds, boolean includeSynthesis, boolean enqueueMissing) {}

    DiffLensComparison.DiffLensResult execute(Command command);
}
