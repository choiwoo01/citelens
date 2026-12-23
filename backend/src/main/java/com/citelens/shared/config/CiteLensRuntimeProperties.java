/*
 * @citelens-id: CL-SHR-CFG-003
 * @citelens-feature: shared
 * @citelens-layer: config
 * @citelens-pattern: ConfigPropertiesRecord
 * @citelens-role: Gemini, 프롬프트 버전, Dry-Run 및 학술 API 외부 설정 불변 record
 * @citelens-reqs: INFRA, NFR-03, NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CFG-003.md
 * @citelens-depends-on: none
 */
package com.citelens.shared.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "citelens")
public record CiteLensRuntimeProperties(
        Llm llm,
        Prompt prompt,
        DryRun dryRun,
        Academic academic
) {
    public record Llm(String provider, Gemini gemini) {}

    public record Gemini(
            String baseUrl,
            String apiKey,
            String filterModel,
            String lensModel,
            String filterThinkingLevel,
            String lensThinkingLevel,
            boolean useBatchApi,
            BigDecimal monthlyBudgetSoftCapUsd,
            BigDecimal monthlyBudgetHardCapUsd
    ) {}

    public record Prompt(
            int lensSchemaVersion,
            String lensPromptVersion,
            String filterPromptVersion
    ) {}

    public record DryRun(int statementTimeoutMs) {}

    public record Academic(OpenAlex openalex, SemanticScholar s2, Arxiv arxiv, Dblp dblp) {}

    public record OpenAlex(
            String baseUrl,
            String mailto,
            String apiKey,
            BigDecimal dailyBudgetWarnUsd,
            BigDecimal dailyBudgetHardCapUsd
    ) {}

    public record SemanticScholar(String baseUrl, String apiKey) {}

    public record Arxiv(String baseUrl, String userAgent) {}

    public record Dblp(boolean enabled, String baseUrl, long minIntervalMs) {}
}
