/*
 * @citelens-id: CL-LNS-AOU-006
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini 기반 Diff Lens 종합 어댑터(월간 예산 가드·응답 1MB 상한·CircuitBreaker)
 * @citelens-reqs: FR-403, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-006.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004, CL-LNS-DOM-010, CL-LNS-POU-006, CL-LNS-POU-010, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.DiffSynthesisLlmPort;
import com.citelens.lens.application.port.out.GeminiMonthlyBudgetGuardPort;
import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GeminiDiffSynthesisAdapter implements DiffSynthesisLlmPort {
    private static final Logger log = LoggerFactory.getLogger(GeminiDiffSynthesisAdapter.class);
    private static final int MAX_PROMPT_CHARS = 10_000;
    private static final int MAX_AXIS_CHARS = 260;
    private static final int MAX_RESPONSE_BYTES = 1024 * 1024;
    private static final long EST_CALL_COST_MICRO_USD = 5_000L;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final CiteLensRuntimeProperties properties;
    private final GeminiMonthlyBudgetGuardPort budgetGuard;
    private final Clock clock;
    private final CircuitBreaker circuitBreaker;
    private final String promptVersion;
    private final int schemaVersion;
    private final String systemPrompt;
    private final JsonNode responseSchema;

    public GeminiDiffSynthesisAdapter(
            RestClient.Builder restClientBuilder, ObjectMapper objectMapper,
            CiteLensRuntimeProperties properties, GeminiMonthlyBudgetGuardPort budgetGuard, Clock clock
    ) throws IOException {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(25_000);
        this.restClient = restClientBuilder.requestFactory(factory).build();
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.budgetGuard = budgetGuard;
        this.clock = clock;
        this.circuitBreaker = CircuitBreaker.of("geminiDiffSynthesis", CircuitBreakerConfig.custom()
                .slidingWindowSize(8).failureRateThreshold(50f).waitDurationInOpenState(Duration.ofSeconds(30))
                .recordException(ex -> !(ex instanceof DomainException de) || de.errorCode() != ErrorCode.EXTERNAL_BUDGET_EXCEEDED)
                .build());
        try (InputStream is = new ClassPathResource("prompts/diff-lens-v1.0.json").getInputStream()) {
            JsonNode spec = objectMapper.readTree(is);
            this.promptVersion = spec.path("promptVersion").asText("diff-lens-v1.0");
            this.schemaVersion = spec.path("schemaVersion").asInt(1);
            this.systemPrompt = spec.path("systemPrompt").asText();
            this.responseSchema = spec.path("outputJsonSchema");
        }
    }

    @Override
    public String promptVersion() { return promptVersion; }

    @Override
    public int schemaVersion() { return schemaVersion; }

    @Override
    public DiffLensComparison.DiffSynthesis synthesize(
            String comparisonHash, List<DiffLensComparison.PaperDescriptor> papers, Map<Long, PaperLens> lensesByPaper
    ) {
        var gemini = properties.llm().gemini();
        if (gemini == null || gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "GEMINI_API_KEY is not configured");
        }
        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", buildPrompt(papers, lensesByPaper))))),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseJsonSchema", responseSchema,
                        "thinkingConfig", Map.of("thinkingLevel", gemini.lensThinkingLevel() != null ? gemini.lensThinkingLevel() : "low")
                )
        );
        try {
            JsonNode response = circuitBreaker.executeSupplier(() -> {
                budgetGuard.reserveMicroUsd(EST_CALL_COST_MICRO_USD);
                return invokeGemini(gemini, payload);
            });
            return parseResponse(comparisonHash, gemini.lensModel(), response);
        } catch (CallNotPermittedException ex) {
            log.warn("Gemini Diff Lens circuit breaker is OPEN");
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens circuit breaker is open; retry later");
        } catch (DomainException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens synthesis failed");
        }
    }

    private JsonNode invokeGemini(CiteLensRuntimeProperties.Gemini gemini, Map<String, Object> payload) {
        String endpoint = gemini.baseUrl() + "/models/" + gemini.lensModel() + ":generateContent";
        return restClient.post().uri(endpoint)
                .header("x-goog-api-key", gemini.apiKey())
                .contentType(MediaType.APPLICATION_JSON).body(payload)
                .exchange((req, resp) -> {
                    int status = resp.getStatusCode().value();
                    if (status < 200 || status >= 300) {
                        log.warn("Gemini Diff Lens HTTP failure: status={}", status);
                        throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens API failed (HTTP " + status + ")");
                    }
                    byte[] body = resp.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
                    if (body.length > MAX_RESPONSE_BYTES) {
                        throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens response exceeded size limit");
                    }
                    return objectMapper.readTree(body);
                });
    }

    private DiffLensComparison.DiffSynthesis parseResponse(String hash, String modelName, JsonNode response) {
        if (response == null) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Empty response from Gemini Diff Lens API");
        }
        String textJson = response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (textJson.isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens response missing JSON payload");
        }
        try {
            JsonNode parsed = objectMapper.readTree(textJson);
            String summary = parsed.path("executiveSummary").asText("").trim();
            if (summary.isEmpty()) {
                throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Diff Lens executiveSummary is missing");
            }
            JsonNode usage = response.path("usageMetadata");
            return new DiffLensComparison.DiffSynthesis(
                    hash, promptVersion, schemaVersion, modelName, summary,
                    parseItems(parsed.path("consensus")), parseItems(parsed.path("conflicts")),
                    parseItems(parsed.path("researchGaps")), false,
                    Math.max(0, usage.path("promptTokenCount").asInt(0)),
                    Math.max(0, usage.path("candidatesTokenCount").asInt(0)),
                    clock.instant()
            );
        } catch (DomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Malformed JSON returned by Gemini Diff Lens API");
        }
    }

    private List<DiffLensComparison.SynthesisItem> parseItems(JsonNode arr) {
        if (arr == null || !arr.isArray()) {
            return List.of();
        }
        List<DiffLensComparison.SynthesisItem> out = new ArrayList<>();
        for (JsonNode n : arr) {
            String axis = n.path("axis").asText("").trim();
            String summary = n.path("summary").asText("").trim();
            List<Long> ids = new ArrayList<>();
            for (JsonNode idNode : n.path("citedPaperIds")) {
                if (idNode.isIntegralNumber()) {
                    ids.add(idNode.asLong());
                }
            }
            if (!axis.isEmpty() && !summary.isEmpty() && !ids.isEmpty()) {
                out.add(new DiffLensComparison.SynthesisItem(axis, summary, ids));
            }
        }
        return out;
    }

    private String buildPrompt(List<DiffLensComparison.PaperDescriptor> papers, Map<Long, PaperLens> lensesByPaper) {
        StringBuilder sb = new StringBuilder();
        for (DiffLensComparison.PaperDescriptor p : papers) {
            PaperLens lens = lensesByPaper.get(p.paperId().value());
            if (lens == null) {
                continue;
            }
            StringBuilder block = new StringBuilder();
            block.append("### paperId=").append(p.paperId().value())
                    .append(" | year=").append(p.publishedYear())
                    .append(" | title=").append(cap(p.title(), 180)).append('\n');
            for (LensAxisType axis : LensAxisType.values()) {
                PaperLens.AxisContent c = lens.axes().get(axis);
                if (c == null || "OMITTED_UNVERIFIED".equals(c.status())) {
                    continue;
                }
                block.append("- ").append(axis.name()).append(": ")
                        .append(cap(firstNonBlank(c.headline(), c.differentiation(), c.gain(), c.boundary(), c.detail()), MAX_AXIS_CHARS))
                        .append('\n');
            }
            if (sb.length() + block.length() > MAX_PROMPT_CHARS && sb.length() > 0) {
                break;
            }
            sb.append(block);
        }
        return sb.toString();
    }

    private String cap(String raw, int max) {
        if (raw == null || raw.length() <= max) {
            return raw == null ? "" : raw;
        }
        int end = Character.isHighSurrogate(raw.charAt(max - 1)) ? max - 1 : max;
        return raw.substring(0, Math.max(0, end));
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }
}
