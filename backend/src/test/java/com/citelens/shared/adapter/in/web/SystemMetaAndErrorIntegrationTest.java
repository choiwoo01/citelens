package com.citelens.shared.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@AutoConfigureMockMvc
@Import(SystemMetaAndErrorIntegrationTest.TestErrorTriggerController.class)
class SystemMetaAndErrorIntegrationTest extends AbstractIntegrationTest {

    private final MockMvc mockMvc;

    @Autowired
    SystemMetaAndErrorIntegrationTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void systemMetaEndpointReturnsExpectedContractWithoutSecrets() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/system/meta"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.service").value("citelens-api"))
                .andExpect(jsonPath("$.llmProvider").value("gemini"))
                .andExpect(jsonPath("$.filterModel").value("gemini-3.5-flash-lite"))
                .andExpect(jsonPath("$.lensModel").value("gemini-helium"))
                .andExpect(jsonPath("$.lensSchemaVersion").value(1))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContainIgnoringCase("apiKey");
        assertThat(body).doesNotContainIgnoringCase("password");
    }

    @Test
    void domainExceptionReturnsRfc7807ProblemDetail() throws Exception {
        mockMvc.perform(get("/test/errors/domain"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("paper 999 missing"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void unexpectedExceptionHidesInternalMessageInProblemDetail() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/errors/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value("Unexpected server error"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("internal db secret");
    }

    @RestController
    static class TestErrorTriggerController {
        @GetMapping("/test/errors/domain")
        public void throwDomain() {
            throw new DomainException(ErrorCode.PAPER_NOT_FOUND, "paper 999 missing");
        }

        @GetMapping("/test/errors/unexpected")
        public void throwUnexpected() {
            throw new RuntimeException("internal db secret");
        }
    }
}
