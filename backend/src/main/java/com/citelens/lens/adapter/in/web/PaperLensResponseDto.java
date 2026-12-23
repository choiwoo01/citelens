/*
 * @citelens-id: CL-LNS-AIN-001
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: PaperLensResponse OpenAPI 1:1 매핑 응답 DTO
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-001.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperLens;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PaperLensResponseDto(
        long paperId,
        String sourceMode,
        int schemaVersion,
        String promptVersion,
        String modelName,
        Map<String, PaperLens.AxisContent> axes,
        List<String> omittedAxes
) {
    public static PaperLensResponseDto from(PaperLens lens) {
        Map<String, PaperLens.AxisContent> out = new LinkedHashMap<>();
        for (LensAxisType type : LensAxisType.values()) {
            PaperLens.AxisContent content = lens.axes().get(type);
            if (content != null) {
                out.put(type.name(), content);
            }
        }
        return new PaperLensResponseDto(
                lens.paperId().value(),
                lens.sourceMode(),
                lens.schemaVersion(),
                lens.promptVersion().value(),
                lens.modelName(),
                out,
                lens.omittedAxes()
        );
    }
}
