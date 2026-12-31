package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

@Tag("NFR-02")
@Tag("NFR-06")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ProbeController.class)
@ExtendWith(OutputCaptureExtension.class)
@WithMockUser
class ErrorHandlingTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void invalidBodyNamesTheFieldAndCarriesCodeAndCorrelationId() throws Exception {
        ResultActions result = mvc.perform(post("/probe/body").header(CorrelationIdFilter.HEADER, "req-1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\" \"}"));

        assertProblem(result, 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.correlationId").value("req-1"))
                .andExpect(jsonPath("$.detail").value("title: must not be blank"));
    }

    @Test
    void malformedJsonIsABadRequest() throws Exception {
        assertProblem(mvc.perform(post("/probe/body").contentType(MediaType.APPLICATION_JSON).content("{\"title\":")),
                400, "VALIDATION_FAILED");
    }

    @Test
    void missingIfMatchIsPreconditionRequired() throws Exception {
        assertProblem(mvc.perform(put("/probe/versioned")), 428, "PRECONDITION_REQUIRED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"3", "*", "W/\"3\"", "\"3\", \"4\""})
    void malformedIfMatchIsABadRequest(String ifMatch) throws Exception {
        assertProblem(mvc.perform(put("/probe/versioned").header(HttpHeaders.IF_MATCH, ifMatch)),
                400, "VALIDATION_FAILED");
    }

    @Test
    void staleIfMatchIsAConflict() throws Exception {
        assertProblem(mvc.perform(put("/probe/versioned").header(HttpHeaders.IF_MATCH, "\"2\"")),
                409, "CONCURRENT_MODIFICATION");
    }

    @Test
    void currentIfMatchSucceedsAndReturnsTheNewEtag() throws Exception {
        mvc.perform(put("/probe/versioned").header(HttpHeaders.IF_MATCH, "\"3\""))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"4\""));
    }

    @ParameterizedTest
    @CsvSource({"optimistic-lock, CONCURRENT_MODIFICATION", "constraint, CONFLICT"})
    void persistenceConflictsAreConflictsWithoutInternalDetail(String kind, String code) throws Exception {
        assertProblem(mvc.perform(get("/probe/fail/{kind}", kind)), 409, code);
    }

    @Test
    void unexpectedFailureHidesDetailFromTheCallerAndLogsItWithoutItsMessage(CapturedOutput output)
            throws Exception {
        ResultActions result = mvc.perform(get("/probe/fail/unexpected")
                .header(CorrelationIdFilter.HEADER, "trace-me-500"));

        assertProblem(result, 500, "INTERNAL_ERROR");
        assertThat(output.getOut().lines().filter(line -> line.contains("Unhandled error")))
                .singleElement()
                .satisfies(line -> assertThat(line)
                        .startsWith("{")
                        .contains("\"correlationId\":\"trace-me-500\"")
                        .contains("\"type\":\"java.lang.IllegalStateException\"",
                                "at com.example.expense.common.ProbeController.fail"));
        assertThat(output.getAll()).doesNotContain(ProbeController.INTERNAL_MESSAGE);
    }

    @Test
    void unknownPathUsesTheSameErrorFormat() throws Exception {
        assertProblem(mvc.perform(get("/no-such-resource")), 404, "NOT_FOUND");
    }

    @Test
    void unsupportedMethodUsesTheSameErrorFormat() throws Exception {
        assertProblem(mvc.perform(post("/probe/page")), 405, "METHOD_NOT_ALLOWED");
    }

    private static ResultActions assertProblem(ResultActions result, int expectedStatus, String code)
            throws Exception {
        result.andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.correlationId").isNotEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist());
        assertNoInternalDetail(result.andReturn().getResponse().getContentAsString());
        return result;
    }

    private static void assertNoInternalDetail(String body) {
        // JSON writes a tab as a backslash and a "t", so a leaked stack frame has that form.
        assertThat(body).doesNotContain(ProbeController.INTERNAL_MESSAGE, "Exception", "com.example", "\\tat ");
    }

    @Test
    void theLeakCheckCatchesAStackFrameWrittenAsJson() {
        // Nothing else that the check looks for, so only the frame can make it fail.
        String leaking = JsonMapper.shared()
                .writeValueAsString(Map.of("detail", "failed\n\tat org.other.Thing.run(Thing.java:1)"));

        assertThatThrownBy(() -> assertNoInternalDetail(leaking)).isInstanceOf(AssertionError.class);
    }
}
