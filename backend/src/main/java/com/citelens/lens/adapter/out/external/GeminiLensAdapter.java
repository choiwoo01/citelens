/*
 * @citelens-id: CL-LNS-AOU-002
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini generateContent(x-goog-api-key, responseJsonSchema, thinkingLevel) 어댑터
 * @citelens-reqs: FR-401, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-002.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-003, CL-LNS-DOM-004, CL-LNS-DOM-005, CL-LNS-POU-003, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.LensLlmPort;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GeminiLensAdapter implements LensLlmPort {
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
        var gemini = properties.llm().gemini();
        if (gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "GEMINI_API_KEY is not configured");
        }

        Map<String, Object> payload = buildRequestPayload(snapshot, gemini.lensThinkingLevel());
        String endpoint = gemini.baseUrl() + "/models/" + gemini.lensModel() + ":generateContent";
        try {
            JsonNode response = restClient.post()
                    .uri(endpoint)
                    .header("x-goog-api-key", gemini.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
            return parseLensResponse(snapshot, schemaVersion, promptVersion, gemini.lensModel(), response);
        } catch (RestClientException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini API invocation failed");
        }
    }

    private Map<String, Object> buildRequestPayload(PaperAbstractSnapshot snapshot, String thinkingLevel) {
        String userText = "Title: " + snapshot.title() + "\nAbstract (sec0_s01): " + snapshot.abstractText();
        Map<String, Object> genConfig = Map.of(
                "responseMimeType", "application/json",
                "responseJsonSchema", responseSchema,
                "thinkingConfig", Map.of("thinkingLevel", thinkingLevel != null ? thinkingLevel : "low")
        );
        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userText)))),
                "generationConfig", genConfig
        );
    }

    private PaperLens parseLensResponse(
            PaperAbstractSnapshot snapshot,
            int schemaVersion,
            String promptVersion,
            String modelName,
            JsonNode response
    ) {
        if (response == null) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Empty response from Gemini API");
        }
        String textJson = response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (textJson.isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini response missing text JSON payload");
        }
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
                    snapshot.paperId(),
                    "ABSTRACT_ONLY",
                    schemaVersion,
                    new PromptVersion(promptVersion),
                    modelName,
                    axes,
                    List.of(),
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
        List<PaperLens.Evidence> evidence = new java.util.ArrayList<>();
        for (JsonNode ev : node.path("evidence")) {
            evidence.add(new PaperLens.Evidence(
                    "Abstract",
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
