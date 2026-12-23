/*
 * @citelens-id: CL-SHR-CFG-003
 * @citelens-feature: shared
 * @citelens-layer: config
 * @citelens-pattern: ConfigPropertiesRecord
 * @citelens-role: Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record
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
        Academic academic,
        Grobid grobid,
        Jobs jobs,
        Ingestion ingestion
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
            BigDecimal monthlyBudgetHardCapUsd,
            String embeddingModel,
            int embeddingDimensions
    ) {}

    public record Prompt(
            int lensSchemaVersion,
            String lensPromptVersion,
            String filterPromptVersion
    ) {}

    public record DryRun(int statementTimeoutMs) {}

    public record Academic(
            OpenAlex openalex,
            SemanticScholar s2,
            Arxiv arxiv,
            Dblp dblp,
            EuropePmc europePmc
    ) {
        public String resolvePoliteUserAgent() {
            if (arxiv != null && arxiv.userAgent() != null && !arxiv.userAgent().isBlank()) {
                return arxiv.userAgent().trim();
            }
            if (openalex != null && openalex.mailto() != null && !openalex.mailto().isBlank()) {
                return "CiteLens/0.1 (mailto:" + openalex.mailto().trim() + ")";
            }
            return "CiteLens/0.1";
        }
    }

    public record OpenAlex(
            String baseUrl,
            String mailto,
            String apiKey,
            BigDecimal dailyBudgetWarnUsd,
            BigDecimal dailyBudgetHardCapUsd
    ) {}

    public record SemanticScholar(boolean enabled, String baseUrl, String apiKey, long minIntervalMs) {}

    public record Arxiv(String baseUrl, String userAgent) {}

    public record Dblp(boolean enabled, String baseUrl, long minIntervalMs) {}

    public record EuropePmc(boolean enabled, String baseUrl, long minIntervalMs) {}

    public record Grobid(boolean enabled, String baseUrl, int timeoutMs) {}

    public record Jobs(boolean pollerEnabled, long pollIntervalMs, int leaseSeconds, int maxRetries) {}

    public record Ingestion(boolean manualTriggerEnabled) {}
}
