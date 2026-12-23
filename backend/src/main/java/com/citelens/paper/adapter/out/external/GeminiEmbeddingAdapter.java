/*
 * @citelens-id: CL-PPR-AOU-002
 * @citelens-feature: paper
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalLlmAdapter
 * @citelens-role: Gemini Embedding 2(embedContent·768d MRL·CircuitBreaker·폴백) 임베딩 어댑터
 * @citelens-reqs: FR-101, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AOU-002.md
 * @citelens-depends-on: CL-PPR-DOM-019, CL-PPR-POU-002, CL-SHR-CFG-003
 */
package com.citelens.paper.adapter.out.external;

import com.citelens.paper.application.port.out.TextEmbeddingPort;
import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class GeminiEmbeddingAdapter implements TextEmbeddingPort {
    private static final Logger log = LoggerFactory.getLogger(GeminiEmbeddingAdapter.class);
    private static final int MAX_DOC_CHARS = 4_000;

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final CircuitBreaker circuitBreaker;

    public GeminiEmbeddingAdapter(
            RestClient.Builder restClientBuilder,
            CiteLensRuntimeProperties properties
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1_500);
        factory.setReadTimeout(2_000);
        this.restClient = restClientBuilder.requestFactory(factory).build();
        this.properties = properties;
        this.circuitBreaker = CircuitBreaker.of("geminiEmbedding", CircuitBreakerConfig.custom()
                .slidingWindowSize(6)
                .minimumNumberOfCalls(2)
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
    }

    @Override
    public Optional<EmbeddingVector> embedQuery(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return embed(text.trim(), "RETRIEVAL_QUERY");
    }

    @Override
    public Optional<EmbeddingVector> embedDocument(String title, String abstractText) {
        String combined = ((title == null ? "" : title.trim()) + "\n"
                + (abstractText == null ? "" : abstractText.trim())).trim();
        if (combined.isEmpty()) {
            return Optional.empty();
        }
        if (combined.length() > MAX_DOC_CHARS) {
            combined = combined.substring(0, MAX_DOC_CHARS);
        }
        return embed(combined, "RETRIEVAL_DOCUMENT");
    }

    private Optional<EmbeddingVector> embed(String text, String taskType) {
        var gemini = properties.llm().gemini();
        if (gemini == null || gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            log.debug("Gemini embedding skipped: GEMINI_API_KEY not configured");
            return Optional.empty();
        }
        String model = gemini.embeddingModel() == null || gemini.embeddingModel().isBlank()
                ? "gemini-embedding-2"
                : gemini.embeddingModel().trim();
        int dims = gemini.embeddingDimensions() > 0
                ? gemini.embeddingDimensions()
                : EmbeddingVector.EXPECTED_DIMENSIONS;
        String endpoint = gemini.baseUrl() + "/models/" + model + ":embedContent";
        Map<String, Object> body = Map.of(
                "model", "models/" + model,
                "content", Map.of("parts", List.of(Map.of("text", text))),
                "taskType", taskType,
                "outputDimensionality", dims
        );
        try {
            return circuitBreaker.executeSupplier(() -> callAndParse(endpoint, gemini.apiKey().trim(), body));
        } catch (RestClientResponseException ex) {
            log.warn("Gemini embedding fallback to lexical search: model={}, status={}", model, ex.getStatusCode().value());
            return Optional.empty();
        } catch (RuntimeException ex) {
            log.warn("Gemini embedding fallback to lexical search due to {}", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private Optional<EmbeddingVector> callAndParse(String endpoint, String apiKey, Map<String, Object> body) {
        JsonNode response = restClient.post()
                .uri(endpoint)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        if (response == null) {
            return Optional.empty();
        }
        JsonNode valuesNode = response.path("embedding").path("values");
        if (!valuesNode.isArray() || valuesNode.size() != EmbeddingVector.EXPECTED_DIMENSIONS) {
            return Optional.empty();
        }
        double[] raw = new double[valuesNode.size()];
        for (int i = 0; i < valuesNode.size(); i++) {
            raw[i] = valuesNode.get(i).asDouble();
        }
        return Optional.of(EmbeddingVector.of(raw));
    }
}
