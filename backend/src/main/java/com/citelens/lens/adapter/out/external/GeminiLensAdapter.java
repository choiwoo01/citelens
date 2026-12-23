/*
 * @citelens-id: CL-LNS-AOU-002
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini generateContent(x-goog-api-key, responseJsonSchema, 단일 축 재시도) 어댑터
 * @citelens-reqs: FR-401, FR-402, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-002.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-LNS-DOM-004, CL-LNS-DOM-005, CL-LNS-DOM-006, CL-LNS-POU-003, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.LensLlmPort;
import com.citelens.lens.domain.IndexedDocument;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperAbstractSnapshot;
import com.citelens.lens.domain.PaperLens;
import com.citelens.lens.domain.PromptVersion;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.util.ArrayList;
import java.util.EnumMap;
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
public class GeminiLensAdapter implements LensLlmPort {
    private static final Logger log = LoggerFactory.getLogger(GeminiLensAdapter.class);
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;
    private final String systemPrompt;
    private final JsonNode responseSchema;

    public GeminiLensAdapter(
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
        try (InputStream is = new ClassPathResource("prompts/lens-v1.0.json").getInputStream()) {
            JsonNode spec = objectMapper.readTree(is);
            this.systemPrompt = spec.path("systemPrompt").asText();
            this.responseSchema = spec.path("outputJsonSchema");
        }
    }

    @Override
    public PaperLens extractAbstractLens(PaperAbstractSnapshot snapshot, int schemaVersion, String promptVersion) {
        return extractDocumentLens(
                IndexedDocument.fromAbstract(snapshot.paperId(), snapshot.title(), snapshot.abstractText()),
                schemaVersion, promptVersion
        );
    }

    @Override
    public PaperLens extractDocumentLens(IndexedDocument doc, int schemaVersion, String promptVersion) {
        var gemini = requireGeminiConfig();
        Map<String, Object> payload = buildPayload(doc.toPromptText(), gemini.lensThinkingLevel(), responseSchema);
        JsonNode response = invokeGemini(gemini, payload);
        return parseLensResponse(doc, schemaVersion, promptVersion, gemini.lensModel(), response);
    }

    @Override
    public PaperLens.AxisContent retryAxis(
            IndexedDocument doc, LensAxisType axis, String failureReason, int schemaVersion, String promptVersion
    ) {
        var gemini = requireGeminiConfig();
        String userText = "Previous quote verification failed for axis " + axis.name()
                + " (" + failureReason + "). Re-extract ONLY axis " + axis.name()
                + " as JSON with exact verbatim sentence quote and valid sentence_id.\n\n"
                + doc.toPromptText();
        Map<String, Object> payload = buildPayload(userText, gemini.lensThinkingLevel(), null);
        JsonNode response = invokeGemini(gemini, payload);
        String textJson = extractTextJson(response);
        try {
            JsonNode root = objectMapper.readTree(textJson);
            JsonNode axisNode = root.has(axis.name()) ? root.path(axis.name()) : root;
            return mapAxis(axisNode);
        } catch (Exception ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Malformed retry JSON for axis " + axis.name());
        }
    }

    private CiteLensRuntimeProperties.Gemini requireGeminiConfig() {
        var gemini = properties.llm().gemini();
        if (gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "GEMINI_API_KEY is not configured");
        }
        return gemini;
    }

    private JsonNode invokeGemini(CiteLensRuntimeProperties.Gemini gemini, Map<String, Object> payload) {
        String endpoint = gemini.baseUrl() + "/models/" + gemini.lensModel() + ":generateContent";
        try {
            return restClient.post()
                    .uri(endpoint)
                    .header("x-goog-api-key", gemini.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            log.warn("Gemini Lens API failed: model={}, status={}", gemini.lensModel(), status);
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, formatGeminiHttpError(status, gemini.lensModel()));
        } catch (RestClientException ex) {
            log.warn("Gemini Lens API transport failure: model={}, err={}", gemini.lensModel(), ex.getClass().getSimpleName());
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini API invocation failed");
        }
    }

    private String formatGeminiHttpError(int status, String model) {
        return switch (status) {
            case 402 -> "Gemini API 402 Payment Required (" + model
                    + "): AI Studio 선불 크레딧 소진 또는 결제 미연결 상태입니다. AI Studio Billing에서 크레딧을 확인하세요.";
            case 401, 403 -> "Gemini API 인증/권한 오류 (HTTP " + status + ", " + model + "): GEMINI_API_KEY 설정을 확인하세요.";
            case 429 -> "Gemini API 호출 한도 초과 (HTTP 429, " + model + "): 잠시 후 재시도하세요.";
            default -> "Gemini API 호출 실패 (HTTP " + status + ", " + model + ")";
        };
    }

    private Map<String, Object> buildPayload(String userText, String thinkingLevel, JsonNode schemaOrNull) {
        Map<String, Object> genConfig = schemaOrNull != null
                ? Map.of(
                        "responseMimeType", "application/json",
                        "responseJsonSchema", schemaOrNull,
                        "thinkingConfig", Map.of("thinkingLevel", thinkingLevel != null ? thinkingLevel : "low"))
                : Map.of(
                        "responseMimeType", "application/json",
                        "thinkingConfig", Map.of("thinkingLevel", thinkingLevel != null ? thinkingLevel : "low"));
        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userText)))),
                "generationConfig", genConfig
        );
    }

    private String extractTextJson(JsonNode response) {
        if (response == null) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Empty response from Gemini API");
        }
        String textJson = response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (textJson.isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini response missing text JSON payload");
        }
        return textJson;
    }

    private PaperLens parseLensResponse(
            IndexedDocument doc, int schemaVersion, String promptVersion, String modelName, JsonNode response
    ) {
        String textJson = extractTextJson(response);
        try {
            JsonNode parsed = objectMapper.readTree(textJson);
            Map<LensAxisType, PaperLens.AxisContent> axes = new EnumMap<>(LensAxisType.class);
            for (LensAxisType axis : LensAxisType.values()) {
                JsonNode node = parsed.path(axis.name());
                if (node.isMissingNode() || !node.isObject()) {
                    throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Missing required axis: " + axis.name());
                }
                axes.put(axis, mapAxis(node));
            }
            JsonNode usage = response.path("usageMetadata");
            return new PaperLens(
                    doc.paperId(), doc.sourceMode(), schemaVersion, new PromptVersion(promptVersion),
                    modelName, axes, List.of(),
                    usage.path("promptTokenCount").asInt(0),
                    usage.path("candidatesTokenCount").asInt(0),
                    clock.instant()
            );
        } catch (DomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Malformed JSON returned by Gemini API");
        }
    }

    private PaperLens.AxisContent mapAxis(JsonNode node) {
        List<PaperLens.Evidence> evidence = new ArrayList<>();
        for (JsonNode ev : node.path("evidence")) {
            evidence.add(new PaperLens.Evidence(
                    "Body",
                    ev.path("sentence_id").asText("sec0_s01"),
                    ev.path("quote").asText(""),
                    1.0
            ));
        }
        return new PaperLens.AxisContent(
                "VERIFIED",
                emptyToNull(node.path("headline").asText("")),
                emptyToNull(node.path("detail").asText("")),
                emptyToNull(node.path("prior_approach").asText("")),
                emptyToNull(node.path("differentiation").asText("")),
                emptyToNull(node.path("gain").asText("")),
                emptyToNull(node.path("cost_or_constraint").asText("")),
                emptyToNull(node.path("boundary").asText("")),
                emptyToNull(node.path("unsolved_point").asText("")),
                evidence
        );
    }

    private String emptyToNull(String val) {
        return val == null || val.isBlank() ? null : val;
    }
}
