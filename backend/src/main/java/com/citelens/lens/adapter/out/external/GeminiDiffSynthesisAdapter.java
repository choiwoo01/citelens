/*
 * @citelens-id: CL-LNS-AOU-006
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini 기반 다중 논문 Diff Lens 합의·상충·연구 공백 종합 어댑터
 * @citelens-reqs: FR-403, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-006.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004, CL-LNS-DOM-010, CL-LNS-POU-006, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.DiffSynthesisLlmPort;
import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class GeminiDiffSynthesisAdapter implements DiffSynthesisLlmPort {
    private static final Logger log = LoggerFactory.getLogger(GeminiDiffSynthesisAdapter.class);
    private static final int MAX_PROMPT_CHARS = 16_000;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;
    private final CircuitBreaker circuitBreaker;
    private final String promptVersion;
    private final int schemaVersion;
    private final String systemPrompt;
    private final JsonNode responseSchema;

    public GeminiDiffSynthesisAdapter(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            CiteLensRuntimeProperties properties,
            Clock clock
    ) throws IOException {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(25_000);
        this.restClient = restClientBuilder.requestFactory(factory).build();
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.clock = clock;
        this.circuitBreaker = CircuitBreaker.of("geminiDiffSynthesis", CircuitBreakerConfig.custom()
                .slidingWindowSize(8).failureRateThreshold(50f).waitDurationInOpenState(Duration.ofSeconds(30)).build());
        try (InputStream is = new ClassPathResource("prompts/diff-lens-v1.0.json").getInputStream()) {
            JsonNode spec = objectMapper.readTree(is);
            this.promptVersion = spec.path("promptVersion").asText("diff-lens-v1.0");
            this.schemaVersion = spec.path("schemaVersion").asInt(1);
            this.systemPrompt = spec.path("systemPrompt").asText();
            this.responseSchema = spec.path("outputJsonSchema");
        }
    }

    @Override
    public String promptVersion() {
        return promptVersion;
    }

    @Override
    public int schemaVersion() {
        return schemaVersion;
    }

    @Override
    public DiffLensComparison.DiffSynthesis synthesize(
            String comparisonHash,
            List<DiffLensComparison.PaperDescriptor> papers,
            Map<Long, PaperLens> lensesByPaper
    ) {
        var gemini = properties.llm().gemini();
        if (gemini == null || gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "GEMINI_API_KEY is not configured");
        }
        String userText = buildPrompt(papers, lensesByPaper);
        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userText)))),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseJsonSchema", responseSchema,
                        "thinkingConfig", Map.of("thinkingLevel",
                                gemini.lensThinkingLevel() != null ? gemini.lensThinkingLevel() : "low")
                )
        );
        try {
            JsonNode response = circuitBreaker.executeSupplier(() -> invokeGemini(gemini, payload));
            return parseResponse(comparisonHash, gemini.lensModel(), response);
        } catch (DomainException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens synthesis failed");
        }
    }

    private JsonNode invokeGemini(CiteLensRuntimeProperties.Gemini gemini, Map<String, Object> payload) {
        String endpoint = gemini.baseUrl() + "/models/" + gemini.lensModel() + ":generateContent";
        try {
            return restClient.post().uri(endpoint)
                    .header("x-goog-api-key", gemini.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload).retrieve().body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            log.warn("Gemini Diff Lens HTTP failure: model={}, status={}", gemini.lensModel(), ex.getStatusCode().value());
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR,
                    "Gemini Diff Lens API failed (HTTP " + ex.getStatusCode().value() + ")");
        } catch (RestClientException ex) {
            log.warn("Gemini Diff Lens transport failure: {}", ex.getClass().getSimpleName());
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Diff Lens API invocation failed");
        }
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
                    parseItems(parsed.path("consensus")),
                    parseItems(parsed.path("conflicts")),
                    parseItems(parsed.path("researchGaps")),
                    false,
                    usage.path("promptTokenCount").asInt(0),
                    usage.path("candidatesTokenCount").asInt(0),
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
            sb.append("### paperId=").append(p.paperId().value())
                    .append(" | year=").append(p.publishedYear())
                    .append(" | title=").append(p.title()).append('\n');
            for (LensAxisType axis : LensAxisType.values()) {
                PaperLens.AxisContent c = lens.axes().get(axis);
                if (c == null || "OMITTED_UNVERIFIED".equals(c.status())) {
                    continue;
                }
                sb.append("- ").append(axis.name()).append(": ")
                        .append(firstNonBlank(c.headline(), c.differentiation(), c.gain(), c.boundary(), c.detail()))
                        .append(" | ").append(firstNonBlank(c.detail(), c.priorApproach(), c.costOrConstraint(), c.unsolvedPoint(), ""))
                        .append('\n');
            }
            if (sb.length() >= MAX_PROMPT_CHARS) {
                break;
            }
        }
        return sb.length() > MAX_PROMPT_CHARS ? sb.substring(0, MAX_PROMPT_CHARS) : sb.toString();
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
