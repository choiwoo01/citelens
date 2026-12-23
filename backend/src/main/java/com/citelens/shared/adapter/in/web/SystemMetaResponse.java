/*
 * @citelens-id: CL-SHR-AIN-003
 * @citelens-feature: shared
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: 시스템 메타 정보 REST 응답 불변 record
 * @citelens-reqs: NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-AIN-003.md
 * @citelens-depends-on: none
 */
package com.citelens.shared.adapter.in.web;

public record SystemMetaResponse(
        String service,
        String llmProvider,
        String filterModel,
        String lensModel,
        int lensSchemaVersion,
        String lensPromptVersion,
        String filterPromptVersion,
        String timestamp
) {}
