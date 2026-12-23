/*
 * @citelens-id: CL-SHR-AIN-002
 * @citelens-feature: shared
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 런타임 LLM·프롬프트 버전 메타 정보 조회 REST 컨트롤러
 * @citelens-reqs: NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-AIN-002.md
 * @citelens-depends-on: CL-SHR-CFG-003, CL-SHR-AIN-003
 * @citelens-endpoints: GET /api/v1/system/meta
 */
package com.citelens.shared.adapter.in.web;

import com.citelens.shared.config.CiteLensRuntimeProperties;
import java.time.Clock;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public class SystemMetaController {
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;

    public SystemMetaController(CiteLensRuntimeProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @GetMapping("/meta")
    public SystemMetaResponse getMeta() {
        return new SystemMetaResponse(
                "citelens-api",
                properties.llm().provider(),
                properties.llm().gemini().filterModel(),
                properties.llm().gemini().lensModel(),
                properties.prompt().lensSchemaVersion(),
                properties.prompt().lensPromptVersion(),
                properties.prompt().filterPromptVersion(),
                clock.instant().toString()
        );
    }
}
