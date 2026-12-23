/*
 * @citelens-id: CL-FLT-AOU-001
 * @citelens-feature: filterassist
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터
 * @citelens-reqs: FR-201, NFR-01, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-AOU-001.md
 * @citelens-depends-on: CL-FLT-DOM-001, CL-FLT-DOM-003, CL-FLT-POU-001, CL-PPR-DOM-004, CL-PPR-DOM-007, CL-PPR-DOM-012, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.filterassist.adapter.out.external;

import com.citelens.filterassist.application.port.out.FilterPresetLlmPort;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.filterassist.domain.PresetType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.VenueTier;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
public class GeminiFilterAssistAdapter implements FilterPresetLlmPort {
    private static final Logger log = LoggerFactory.getLogger(GeminiFilterAssistAdapter.class);
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final CiteLensRuntimeProperties properties;
    private final CircuitBreaker circuitBreaker;
    private final String systemPrompt;
    private final JsonNode responseSchema;

    public GeminiFilterAssistAdapter(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            CiteLensRuntimeProperties properties
    ) throws IOException {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1_500);
        factory.setReadTimeout(2_000);
        this.restClient = restClientBuilder.requestFactory(factory).build();
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.circuitBreaker = CircuitBreaker.of("geminiFilterAssist", CircuitBreakerConfig.custom()
                .failureRateThreshold(50f)
                .slidingWindowSize(4)
                .minimumNumberOfCalls(2)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
        try (InputStream is = new ClassPathResource("prompts/filter-assist-v1.0.json").getInputStream()) {
            JsonNode spec = objectMapper.readTree(is);
            this.systemPrompt = spec.path("systemPrompt").asText();
            this.responseSchema = spec.path("outputJsonSchema");
        }
    }

    @Override
    public List<FilterPresetAst> generatePresets(
            String question,
            DomainProfile domainProfile,
            boolean peerReviewedOnly
    ) {
        var gemini = properties.llm().gemini();
        if (gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini API key not configured");
        }
        String endpoint = gemini.baseUrl() + "/models/" + gemini.filterModel() + ":generateContent";
        Map<String, Object> payload = buildPayload(question, domainProfile, peerReviewedOnly, gemini.filterThinkingLevel());
        try {
            return circuitBreaker.executeSupplier(() -> callAndParse(endpoint, gemini.apiKey(), payload));
        } catch (CallNotPermittedException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Filter assist circuit breaker is open");
        } catch (RestClientResponseException ex) {
            log.warn("Gemini FilterAssist API failed: model={}, status={}", gemini.filterModel(), ex.getStatusCode().value());
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini filter assist HTTP " + ex.getStatusCode().value());
        } catch (RestClientException ex) {
            log.warn("Gemini FilterAssist API transport failure: model={}, err={}", gemini.filterModel(), ex.getClass().getSimpleName());
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini filter assist request failed");
        }
    }

    private List<FilterPresetAst> callAndParse(String endpoint, String apiKey, Map<String, Object> payload) {
        JsonNode response = restClient.post()
                .uri(endpoint)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);
        return parsePresets(response);
    }

    private Map<String, Object> buildPayload(
            String question,
            DomainProfile domainProfile,
            boolean peerReviewedOnly,
            String thinkingLevel
    ) {
        String userText = "DomainProfile: " + domainProfile.name()
                + "\nPeerReviewedOnly: " + peerReviewedOnly
                + "\nQuestion: " + question;
        Map<String, Object> genConfig = Map.of(
                "responseMimeType", "application/json",
                "responseJsonSchema", responseSchema,
                "thinkingConfig", Map.of("thinkingLevel", thinkingLevel != null ? thinkingLevel : "minimal")
        );
        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userText)))),
                "generationConfig", genConfig
        );
    }

    private List<FilterPresetAst> parsePresets(JsonNode response) {
        if (response == null) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Empty response from Gemini filter assist");
        }
        String textJson = response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (textJson.isBlank()) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Missing JSON payload from Gemini filter assist");
        }
        try {
            JsonNode presetsNode = objectMapper.readTree(textJson).path("presets");
            if (!presetsNode.isArray() || presetsNode.size() != 3) {
                throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Gemini presets array must have 3 items");
            }
            List<FilterPresetAst> result = new ArrayList<>();
            Set<PresetType> seen = EnumSet.noneOf(PresetType.class);
            for (JsonNode item : presetsNode) {
                FilterPresetAst ast = mapPreset(item);
                if (!seen.add(ast.presetType())) {
                    throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Duplicate preset_type returned");
                }
                result.add(ast);
            }
            return List.copyOf(result);
        } catch (DomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "Malformed filter assist JSON payload");
        }
    }

    private FilterPresetAst mapPreset(JsonNode node) {
        PresetType type = PresetType.valueOf(node.path("preset_type").asText());
        String rationale = node.path("rationale").asText("");
        List<String> keywords = readStrings(node.path("keywords"));
        List<String> categories = readStrings(node.path("categories"));
        Integer yearFrom = node.path("year_from").isNumber() ? node.path("year_from").asInt() : null;
        Integer yearTo = node.path("year_to").isNumber() ? node.path("year_to").asInt() : null;
        List<VenueTier> tiers = readStrings(node.path("venue_tiers")).stream()
                .map(VenueTier::valueOf)
                .toList();
        Boolean hasCode = node.path("has_code").isBoolean() && node.path("has_code").asBoolean() ? Boolean.TRUE : null;
        int minCitations = node.path("min_citations").asInt(0);
        PaperSortBy sortBy = PaperSortBy.valueOf(node.path("sort_by").asText("CITATION_ACCELERATION"));
        return new FilterPresetAst(type, rationale, keywords, categories, yearFrom, yearTo, tiers, hasCode, minCitations, sortBy);
    }

    private List<String> readStrings(JsonNode arrayNode) {
        if (!arrayNode.isArray()) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (JsonNode elem : arrayNode) {
            if (elem.isTextual()) {
                items.add(elem.asText());
            }
        }
        return items;
    }
}
