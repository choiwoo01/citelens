/*
 * @citelens-id: CL-LNS-AOU-008
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini 저자 관점 진화 궤적 어댑터(월간 예산 가드·10K자 상한·응답 1MB 상한·CircuitBreaker)
 * @citelens-reqs: FR-404, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-008.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-004, CL-LNS-DOM-011, CL-LNS-POU-007, CL-LNS-POU-008, CL-LNS-POU-010, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.AuthorTrajectoryLlmPort;
import com.citelens.lens.application.port.out.AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper;
import com.citelens.lens.application.port.out.GeminiMonthlyBudgetGuardPort;
import com.citelens.lens.domain.AuthorTrajectory;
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
public class GeminiAuthorTrajectoryAdapter implements AuthorTrajectoryLlmPort {
    private static final Logger log = LoggerFactory.getLogger(GeminiAuthorTrajectoryAdapter.class);
    private static final int MAX_PROMPT_CHARS = 10_000;
    private static final int MAX_AXIS_CHARS = 180;
    private static final int MAX_QUOTE_CHARS = 240;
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

    public GeminiAuthorTrajectoryAdapter(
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
        this.circuitBreaker = CircuitBreaker.of("geminiAuthorTrajectory", CircuitBreakerConfig.custom()
                .slidingWindowSize(8).failureRateThreshold(50f).waitDurationInOpenState(Duration.ofSeconds(30))
                .recordException(ex -> !(ex instanceof DomainException de) || de.errorCode() != ErrorCode.EXTERNAL_BUDGET_EXCEEDED)
                .build());
        try (InputStream is = new ClassPathResource("prompts/author-trajectory-v1.0.json").getInputStream()) {
            JsonNode spec = objectMapper.readTree(is);
            this.promptVersion = spec.path("promptVersion").asText("author-trajectory-v1.0");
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
    public AuthorTrajectory.TrajectoryView generate(
            AuthorTrajectory.AuthorProfile author, List<AnalyzedAuthorPaper> papers, String sourceFingerprint
    ) {
        var gemini = properties.llm().gemini();
        if (gemini == null || gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "GEMINI_API_KEY is not configured");
        }
        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", buildPrompt(author, papers))))),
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
            return parseResponse(author, papers, sourceFingerprint, gemini.lensModel(), response);
        } catch (CallNotPermittedException ex) {
            log.warn("Gemini Author Trajectory circuit breaker is OPEN");
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Author Trajectory circuit breaker is open; retry later");
        } catch (DomainException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Author Trajectory synthesis failed");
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
                        log.warn("Gemini Author Trajectory HTTP failure: status={}", status);
                        throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Author Trajectory API failed (HTTP " + status + ")");
                    }
                    byte[] body = resp.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
                    if (body.length > MAX_RESPONSE_BYTES) {
                        throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Trajectory response exceeded size limit");
                    }
                    return objectMapper.readTree(body);
                });
    }

    private AuthorTrajectory.TrajectoryView parseResponse(
            AuthorTrajectory.AuthorProfile author, List<AnalyzedAuthorPaper> papers,
            String sourceFingerprint, String modelName, JsonNode response
    ) {
        if (response == null) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Empty response from Gemini Trajectory API");
        }
        String textJson = response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (textJson.isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini Trajectory response missing JSON payload");
        }
        try {
            JsonNode parsed = objectMapper.readTree(textJson);
            String evolution = parsed.path("overallEvolution").asText("").trim();
            if (evolution.isEmpty()) {
                throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Trajectory overallEvolution is missing");
            }
            JsonNode usage = response.path("usageMetadata");
            return new AuthorTrajectory.TrajectoryView(
                    author, promptVersion, schemaVersion, sourceFingerprint, false, modelName, evolution,
                    papers.stream().map(AnalyzedAuthorPaper::paper).toList(), parseShifts(parsed.path("shifts")), 0,
                    Math.max(0, usage.path("promptTokenCount").asInt(0)),
                    Math.max(0, usage.path("candidatesTokenCount").asInt(0)),
                    clock.instant()
            );
        } catch (DomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Malformed JSON returned by Gemini Trajectory API");
        }
    }

    private List<AuthorTrajectory.TrajectoryShift> parseShifts(JsonNode shiftsNode) {
        if (shiftsNode == null || !shiftsNode.isArray()) {
            return List.of();
        }
        List<AuthorTrajectory.TrajectoryShift> out = new ArrayList<>();
        for (JsonNode n : shiftsNode) {
            List<AuthorTrajectory.EvidenceRef> refs = new ArrayList<>();
            for (JsonNode r : n.path("evidenceRefs")) {
                if (r.path("paperId").isIntegralNumber() && !r.path("sentenceId").asText("").isBlank()) {
                    refs.add(new AuthorTrajectory.EvidenceRef(
                            r.path("paperId").asLong(), r.path("sentenceId").asText(), r.path("quote").asText(""), false
                    ));
                }
            }
            out.add(new AuthorTrajectory.TrajectoryShift(
                    n.path("fromPaperId").asLong(), n.path("toPaperId").asLong(),
                    n.path("axis").asText("FRAMING"), n.path("shiftSummary").asText(""), "PENDING", refs
            ));
        }
        return out;
    }

    private String buildPrompt(AuthorTrajectory.AuthorProfile author, List<AnalyzedAuthorPaper> papers) {
        StringBuilder sb = new StringBuilder();
        sb.append("Author: ").append(cap(author.displayName(), 120))
                .append(" (").append(author.openAlexAuthorId()).append(")\n");
        for (AnalyzedAuthorPaper item : papers) {
            var p = item.paper();
            StringBuilder block = new StringBuilder();
            block.append("\n### paperId=").append(p.paperId())
                    .append(" | year=").append(p.publishedYear())
                    .append(" | title=").append(cap(p.title(), 160)).append('\n');
            for (LensAxisType axis : LensAxisType.values()) {
                PaperLens.AxisContent c = item.lens().axes().get(axis);
                if (c == null || "OMITTED_UNVERIFIED".equals(c.status())) {
                    continue;
                }
                block.append("- ").append(axis.name()).append(": ")
                        .append(cap(firstNonBlank(c.headline(), c.differentiation(), c.gain(), c.boundary(), c.detail()), MAX_AXIS_CHARS))
                        .append('\n');
                if (!c.evidence().isEmpty()) {
                    PaperLens.Evidence ev = c.evidence().get(0);
                    block.append("  * [").append(p.paperId()).append(", ").append(ev.sentenceId())
                            .append("] ").append(cap(ev.verbatimQuote(), MAX_QUOTE_CHARS)).append('\n');
                }
            }
            if (sb.length() + block.length() > MAX_PROMPT_CHARS && sb.length() > 100) {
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
