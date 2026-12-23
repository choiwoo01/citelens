package com.citelens.lens;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class GeminiLensWireMockIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideGemini(DynamicPropertyRegistry registry) {
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "wiremock-dummy-gemini-key");
        registry.add("citelens.llm.gemini.lens-model", () -> "gemini-helium");
        registry.add("citelens.llm.gemini.lens-thinking-level", () -> "low");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private long paperId;

    @Autowired
    GeminiLensWireMockIntegrationTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void setup() {
        WIREMOCK.resetAll();
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        paperId = jdbcTemplate.queryForObject(
                "INSERT INTO papers (title, abstract_text, published_year, venue_tier, review_status) VALUES ('Attention Is All You Need', 'We propose a new simple network architecture, the Transformer.', 2017, 'TOP_CONF', 'VERIFIED_HIGH') RETURNING id",
                Long.class
        );
    }

    @Test
    void extractsPersistsAndDeduplicatesRepeatedCalls() throws Exception {
        String geminiPayload = """
                {
                  "candidates": [{
                    "content": {
                      "parts": [{
                        "text": "{\\"FRAMING\\":{\\"headline\\":\\"순환 없는 병렬 시퀀스 모델링\\",\\"detail\\":\\"순차 병목 제거\\",\\"evidence\\":[{\\"sentence_id\\":\\"sec0_s01\\",\\"quote\\":\\"We propose a new simple network architecture\\"}]},\\"ASSUMPTIONS\\":{\\"headline\\":\\"병렬 연산 자원 가정\\",\\"detail\\":\\"GPU 환경\\",\\"evidence\\":[{\\"sentence_id\\":\\"sec0_s01\\",\\"quote\\":\\"Transformer\\"}]},\\"POSITIONING\\":{\\"prior_approach\\":\\"RNN\\",\\"differentiation\\":\\"Self-attention\\",\\"evidence\\":[{\\"sentence_id\\":\\"sec0_s01\\",\\"quote\\":\\"network architecture\\"}]},\\"TRADEOFFS\\":{\\"gain\\":\\"병렬화\\",\\"cost_or_constraint\\":\\"O(n^2) 메모리\\",\\"evidence\\":[{\\"sentence_id\\":\\"sec0_s01\\",\\"quote\\":\\"simple network\\"}]},\\"LIMITATIONS\\":{\\"boundary\\":\\"긴 시퀀스\\",\\"unsolved_point\\":\\"초장문 효율\\",\\"evidence\\":[{\\"sentence_id\\":\\"sec0_s01\\",\\"quote\\":\\"the Transformer.\\"}]}}"
                      }]
                    }
                  }],
                  "usageMetadata": {"promptTokenCount": 320, "candidatesTokenCount": 180}
                }
                """;
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .withHeader("x-goog-api-key", equalTo("wiremock-dummy-gemini-key"))
                .withRequestBody(matchingJsonPath("$.generationConfig.responseJsonSchema"))
                .withRequestBody(matchingJsonPath("$.generationConfig.thinkingConfig.thinkingLevel", equalTo("low")))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(geminiPayload)));

        mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetMode\":\"ABSTRACT_FALLBACK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.promptVersion").value("lens-v1.0"));

        mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetMode\":\"ABSTRACT_FALLBACK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));

        WIREMOCK.verify(1, postRequestedFor(urlPathEqualTo("/models/gemini-helium:generateContent")));

        mockMvc.perform(get("/api/v1/papers/" + paperId + "/lens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceMode").value("ABSTRACT_ONLY"))
                .andExpect(jsonPath("$.modelName").value("gemini-helium"))
                .andExpect(jsonPath("$.promptVersion").value("lens-v1.0"))
                .andExpect(jsonPath("$.axes.FRAMING.headline").value("순환 없는 병렬 시퀀스 모델링"))
                .andExpect(jsonPath("$.axes.LIMITATIONS.boundary").value("긴 시퀀스"));
    }

    @Test
    void blocksRetractedAndPreprintPapersWithoutCallingGemini() throws Exception {
        long retractedId = jdbcTemplate.queryForObject(
                "INSERT INTO papers (title, abstract_text, published_year, venue_tier, review_status) VALUES ('Retracted Paper', 'Abstract.', 2023, 'TOP_JOURNAL', 'RETRACTED') RETURNING id",
                Long.class
        );
        long preprintId = jdbcTemplate.queryForObject(
                "INSERT INTO papers (title, abstract_text, published_year, venue_tier, review_status) VALUES ('Unreviewed Preprint', 'Abstract.', 2025, 'PREPRINT_ONLY', 'PREPRINT') RETURNING id",
                Long.class
        );

        mockMvc.perform(post("/api/v1/papers/" + retractedId + "/lens/jobs"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));

        mockMvc.perform(post("/api/v1/papers/" + preprintId + "/lens/jobs"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));

        WIREMOCK.verify(0, postRequestedFor(urlPathEqualTo("/models/gemini-helium:generateContent")));
    }

    @Test
    void handles429AndMalformedJsonWithoutLeakingApiKey() throws Exception {
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(429).withBody("rate limited")));
        MvcResult r429 = mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetMode\":\"ABSTRACT_FALLBACK\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"))
                .andReturn();
        assertThat(r429.getResponse().getContentAsString()).doesNotContain("wiremock-dummy-gemini-key");

        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"not-json\"}]}}]}")));
        mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetMode\":\"ABSTRACT_FALLBACK\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"));
    }

    @Test
    void handles402PaymentRequiredWithActionableDetailWithoutLeakingApiKey() throws Exception {
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(402).withBody("prepayment credits depleted")));

        MvcResult r402 = mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetMode\":\"ABSTRACT_FALLBACK\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"))
                .andReturn();
        String body = r402.getResponse().getContentAsString();
        assertThat(body).contains("402 Payment Required");
        assertThat(body).doesNotContain("wiremock-dummy-gemini-key");
    }

    @Test
    void returns204WhenAllowEmptyIsTrueAnd404ByDefaultForUnanalyzedPaper() throws Exception {
        mockMvc.perform(get("/api/v1/papers/" + paperId + "/lens").param("allowEmpty", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/papers/" + paperId + "/lens"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));
    }
}
